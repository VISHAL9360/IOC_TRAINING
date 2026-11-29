package com.srms.service.impl;

import com.srms.dto.PageResponse;
import com.srms.dto.ServiceRequestDto;
import com.srms.entity.*;
import com.srms.enums.AccountStatus;
import com.srms.enums.NotificationType;
import com.srms.enums.Priority;
import com.srms.enums.RequestStatus;
import com.srms.enums.Role;
import com.srms.exception.AccessDeniedBusinessException;
import com.srms.exception.BusinessRuleException;
import com.srms.exception.DuplicateResourceException;
import com.srms.exception.ResourceNotFoundException;
import com.srms.mapper.EntityMapper;
import com.srms.repository.*;
import com.srms.security.CustomUserDetails;
import com.srms.security.SecurityUtils;
import com.srms.service.AuditLogService;
import com.srms.service.FileStorageService;
import com.srms.service.NotificationService;
import com.srms.service.ServiceRequestService;
import com.srms.validation.WorkflowTransitionValidator;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class ServiceRequestServiceImpl implements ServiceRequestService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "createdAt", "updatedAt", "slaDeadline", "priority", "status", "requestNumber", "title"
    );

    private final ServiceRequestRepository requestRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final SubcategoryRepository subcategoryRepository;
    private final SlaPolicyRepository slaPolicyRepository;
    private final RequestCommentRepository commentRepository;
    private final RequestAttachmentRepository attachmentRepository;
    private final RequestStatusHistoryRepository historyRepository;
    private final FeedbackRepository feedbackRepository;
    private final WorkflowTransitionValidator transitionValidator;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final FileStorageService fileStorageService;
    private final SecurityUtils securityUtils;
    private final EntityMapper mapper;
    private final int maxReopenWindowDays;

    public ServiceRequestServiceImpl(
            ServiceRequestRepository requestRepository,
            UserRepository userRepository,
            CategoryRepository categoryRepository,
            SubcategoryRepository subcategoryRepository,
            SlaPolicyRepository slaPolicyRepository,
            RequestCommentRepository commentRepository,
            RequestAttachmentRepository attachmentRepository,
            RequestStatusHistoryRepository historyRepository,
            FeedbackRepository feedbackRepository,
            WorkflowTransitionValidator transitionValidator,
            NotificationService notificationService,
            AuditLogService auditLogService,
            FileStorageService fileStorageService,
            SecurityUtils securityUtils,
            EntityMapper mapper,
            @Value("${app.reopen.max-reopen-window-days:14}") int maxReopenWindowDays) {
        this.requestRepository = requestRepository;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.subcategoryRepository = subcategoryRepository;
        this.slaPolicyRepository = slaPolicyRepository;
        this.commentRepository = commentRepository;
        this.attachmentRepository = attachmentRepository;
        this.historyRepository = historyRepository;
        this.feedbackRepository = feedbackRepository;
        this.transitionValidator = transitionValidator;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.fileStorageService = fileStorageService;
        this.securityUtils = securityUtils;
        this.mapper = mapper;
        this.maxReopenWindowDays = maxReopenWindowDays;
    }

    @Override
    @Transactional
    public ServiceRequestDto.DetailResponse createRequest(ServiceRequestDto.CreateRequest dto) {
        User actor = getCurrentUserEntity();
        Category category = categoryRepository.findById(dto.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        if (!Boolean.TRUE.equals(category.getActive())) {
            throw new BusinessRuleException("Selected category is inactive");
        }

        Subcategory subcategory = null;
        if (dto.getSubcategoryId() != null) {
            subcategory = subcategoryRepository.findById(dto.getSubcategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Subcategory not found"));
            if (!subcategory.getCategory().getId().equals(category.getId())) {
                throw new BusinessRuleException("Subcategory does not belong to the selected category");
            }
        }

        Priority priority = resolveInitialPriority(dto.getPriority(), category);
        SlaDurations sla = resolveSlaDurations(priority, category);
        LocalDateTime now = LocalDateTime.now();

        ServiceRequest sr = new ServiceRequest();
        sr.setRequestNumber(generateUniqueRequestNumber());
        sr.setTitle(dto.getTitle().trim());
        sr.setDescription(dto.getDescription().trim());
        sr.setCustomer(actor);
        sr.setCategory(category);
        sr.setSubcategory(subcategory);
        sr.setPriority(priority);
        sr.setStatus(RequestStatus.NEW);
        sr.setLocation(dto.getLocation() != null ? dto.getLocation().trim() : null);
        sr.setAdditionalInfo(dto.getAdditionalInfo() != null ? dto.getAdditionalInfo().trim() : null);
        sr.setCreatedAt(now);
        sr.setSlaDeadline(now.plusMinutes(sla.resolutionMinutes()));
        sr.setResponseSlaDeadline(now.plusMinutes(sla.responseMinutes()));
        sr.setEscalated(priority == Priority.CRITICAL);

        ServiceRequest saved = requestRepository.save(sr);
        recordHistory(saved, null, RequestStatus.NEW, actor, "Service request submitted");

        notificationService.notifyUser(
                actor,
                "Request Submitted: " + saved.getRequestNumber(),
                "Your service request \"" + saved.getTitle() + "\" has been logged.",
                NotificationType.REQUEST_CREATED,
                saved
        );
        notificationService.notifyAdmins(
                "New Service Request: " + saved.getRequestNumber(),
                actor.getFullName() + " submitted \"" + saved.getTitle() + "\" (" + saved.getPriority() + ").",
                NotificationType.REQUEST_CREATED,
                saved
        );
        auditLogService.record(actor, "REQUEST_CREATED", "SERVICE_REQUEST", saved.getId(),
                "Created " + saved.getRequestNumber() + " [" + saved.getPriority() + "]");

        return buildDetailResponse(saved, actor);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ServiceRequestDto.SummaryResponse> getRequests(
            String search,
            RequestStatus status,
            Priority priority,
            Long categoryId,
            Long assignedAgentId,
            LocalDate fromDate,
            LocalDate toDate,
            boolean overdueOnly,
            int page,
            int size,
            String sortBy,
            String sortDir) {
        CustomUserDetails current = securityUtils.getCurrentUser();
        Specification<ServiceRequest> spec = buildFilterSpec(
                current, search, status, priority, categoryId, assignedAgentId, fromDate, toDate, overdueOnly);

        String safeSort = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "createdAt";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;

        Page<ServiceRequest> result = requestRepository.findAll(spec, PageRequest.of(page, size, Sort.by(direction, safeSort)));
        List<ServiceRequestDto.SummaryResponse> content = result.getContent().stream()
                .map(mapper::toRequestSummary)
                .toList();

        return new PageResponse<>(content, result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages(), result.isLast());
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceRequestDto.DetailResponse getRequestById(Long id) {
        User actor = getCurrentUserEntity();
        ServiceRequest sr = findRequest(id);
        enforceViewAccess(sr, actor);
        return buildDetailResponse(sr, actor);
    }

    @Override
    @Transactional
    public ServiceRequestDto.DetailResponse updateRequest(Long id, ServiceRequestDto.UpdateRequest dto) {
        User actor = getCurrentUserEntity();
        ServiceRequest sr = findRequest(id);

        if (actor.getRole() == Role.CUSTOMER && !sr.getCustomer().getId().equals(actor.getId())) {
            throw new AccessDeniedBusinessException("You can only edit your own requests");
        }
        if (actor.getRole() == Role.SUPPORT_AGENT) {
            throw new AccessDeniedBusinessException("Support agents cannot edit customer request core fields");
        }
        if (sr.getStatus() == RequestStatus.CLOSED || sr.getStatus() == RequestStatus.ARCHIVED) {
            throw new BusinessRuleException("Closed or archived requests cannot be edited");
        }

        Category category = categoryRepository.findById(dto.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        Subcategory subcategory = null;
        if (dto.getSubcategoryId() != null) {
            subcategory = subcategoryRepository.findById(dto.getSubcategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Subcategory not found"));
            if (!subcategory.getCategory().getId().equals(category.getId())) {
                throw new BusinessRuleException("Subcategory does not belong to selected category");
            }
        }

        sr.setTitle(dto.getTitle().trim());
        sr.setDescription(dto.getDescription().trim());
        sr.setCategory(category);
        sr.setSubcategory(subcategory);
        sr.setLocation(dto.getLocation() != null ? dto.getLocation().trim() : null);
        sr.setAdditionalInfo(dto.getAdditionalInfo() != null ? dto.getAdditionalInfo().trim() : null);

        ServiceRequest saved = requestRepository.save(sr);
        auditLogService.record(actor, "REQUEST_UPDATED", "SERVICE_REQUEST", saved.getId(),
                "Updated details of " + saved.getRequestNumber());
        return buildDetailResponse(saved, actor);
    }

    @Override
    @Transactional
    public ServiceRequestDto.DetailResponse updateStatus(Long id, ServiceRequestDto.StatusUpdateRequest dto) {
        User actor = getCurrentUserEntity();
        ServiceRequest sr = findRequest(id);

        if (actor.getRole() == Role.CUSTOMER) {
            throw new AccessDeniedBusinessException("Customers cannot directly transition request statuses");
        }
        if (actor.getRole() == Role.SUPPORT_AGENT) {
            if (sr.getAssignedAgent() == null || !sr.getAssignedAgent().getId().equals(actor.getId())) {
                throw new AccessDeniedBusinessException("Support agents can only update requests assigned to them");
            }
            if (dto.getStatus() == RequestStatus.ARCHIVED) {
                throw new AccessDeniedBusinessException("Only administrators can archive requests");
            }
        }

        RequestStatus oldStatus = sr.getStatus();
        RequestStatus newStatus = dto.getStatus();
        transitionValidator.validateTransition(oldStatus, newStatus);

        LocalDateTime now = LocalDateTime.now();
        sr.setStatus(newStatus);
        if (newStatus == RequestStatus.IN_PROGRESS && sr.getFirstResponseAt() == null) {
            sr.setFirstResponseAt(now);
        }
        if (newStatus == RequestStatus.RESOLVED) {
            sr.setResolvedAt(now);
        }
        if (newStatus == RequestStatus.CLOSED) {
            if (sr.getResolvedAt() == null) {
                sr.setResolvedAt(now);
            }
            sr.setClosedAt(now);
        }

        ServiceRequest saved = requestRepository.save(sr);
        String remarks = (dto.getRemarks() != null && !dto.getRemarks().isBlank())
                ? dto.getRemarks().trim()
                : "Status changed from " + oldStatus + " to " + newStatus;
        recordHistory(saved, oldStatus, newStatus, actor, remarks);

        notificationService.notifyUser(
                saved.getCustomer(),
                "Status Updated: " + saved.getRequestNumber(),
                "Your request status is now " + newStatus.name().replace('_', ' ') + ".",
                newStatus == RequestStatus.RESOLVED ? NotificationType.REQUEST_RESOLVED : NotificationType.STATUS_CHANGED,
                saved
        );
        if (saved.getAssignedAgent() != null && !saved.getAssignedAgent().getId().equals(actor.getId())) {
            notificationService.notifyUser(
                    saved.getAssignedAgent(),
                    "Request Updated: " + saved.getRequestNumber(),
                    "Status changed to " + newStatus.name() + " by " + actor.getFullName(),
                    NotificationType.STATUS_CHANGED,
                    saved
            );
        }

        auditLogService.record(actor, "STATUS_CHANGED", "SERVICE_REQUEST", saved.getId(),
                saved.getRequestNumber() + ": " + oldStatus + " -> " + newStatus);
        return buildDetailResponse(saved, actor);
    }

    @Override
    @Transactional
    public ServiceRequestDto.DetailResponse assignAgent(Long id, ServiceRequestDto.AssignAgentRequest dto) {
        User actor = getCurrentUserEntity();
        ServiceRequest sr = findRequest(id);

        if (actor.getRole() == Role.CUSTOMER) {
            throw new AccessDeniedBusinessException("Customers cannot assign requests");
        }
        if (actor.getRole() == Role.SUPPORT_AGENT) {
            if (sr.getAssignedAgent() != null || !actor.getId().equals(dto.getAgentId())) {
                throw new AccessDeniedBusinessException("Support agents can only claim unassigned requests for themselves");
            }
        }
        if (sr.getStatus() == RequestStatus.CLOSED || sr.getStatus() == RequestStatus.ARCHIVED) {
            throw new BusinessRuleException("Cannot assign a closed or archived request");
        }

        User agent = userRepository.findById(dto.getAgentId())
                .orElseThrow(() -> new ResourceNotFoundException("Support agent not found"));
        if (agent.getRole() != Role.SUPPORT_AGENT || agent.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new BusinessRuleException("Target user must be an active support agent");
        }

        RequestStatus oldStatus = sr.getStatus();
        sr.setAssignedAgent(agent);
        if (oldStatus == RequestStatus.NEW || oldStatus == RequestStatus.OPEN) {
            sr.setStatus(RequestStatus.ASSIGNED);
        }

        ServiceRequest saved = requestRepository.save(sr);
        String remark = (dto.getRemarks() != null && !dto.getRemarks().isBlank())
                ? dto.getRemarks().trim()
                : "Assigned to " + agent.getFullName();
        recordHistory(saved, oldStatus, saved.getStatus(), actor, remark);

        notificationService.notifyUser(
                agent,
                "Request Assigned: " + saved.getRequestNumber(),
                "You have been assigned to \"" + saved.getTitle() + "\" (" + saved.getPriority() + ").",
                NotificationType.REQUEST_ASSIGNED,
                saved
        );
        notificationService.notifyUser(
                saved.getCustomer(),
                "Agent Assigned: " + saved.getRequestNumber(),
                agent.getFullName() + " has been assigned to your service request.",
                NotificationType.REQUEST_ASSIGNED,
                saved
        );

        auditLogService.record(actor, "REQUEST_ASSIGNED", "SERVICE_REQUEST", saved.getId(),
                saved.getRequestNumber() + " assigned to " + agent.getEmail());
        return buildDetailResponse(saved, actor);
    }

    @Override
    @Transactional
    public ServiceRequestDto.DetailResponse updatePriority(Long id, ServiceRequestDto.PriorityUpdateRequest dto) {
        User actor = getCurrentUserEntity();
        ServiceRequest sr = findRequest(id);

        if (actor.getRole() == Role.CUSTOMER) {
            throw new AccessDeniedBusinessException("Customers cannot change ticket priority");
        }
        if (actor.getRole() == Role.SUPPORT_AGENT
                && (sr.getAssignedAgent() == null || !sr.getAssignedAgent().getId().equals(actor.getId()))) {
            throw new AccessDeniedBusinessException("Only assigned support agents or admins can change priority");
        }
        if (sr.getStatus() == RequestStatus.CLOSED || sr.getStatus() == RequestStatus.ARCHIVED) {
            throw new BusinessRuleException("Cannot update priority on a closed or archived request");
        }

        Priority oldPriority = sr.getPriority();
        sr.setPriority(dto.getPriority());

        if (sr.getStatus() != RequestStatus.RESOLVED) {
            SlaDurations durations = resolveSlaDurations(dto.getPriority(), sr.getCategory());
            sr.setSlaDeadline(sr.getCreatedAt().plusMinutes(durations.resolutionMinutes()));
            sr.setResponseSlaDeadline(sr.getCreatedAt().plusMinutes(durations.responseMinutes()));
        }

        ServiceRequest saved = requestRepository.save(sr);
        auditLogService.record(actor, "PRIORITY_CHANGED", "SERVICE_REQUEST", saved.getId(),
                saved.getRequestNumber() + ": " + oldPriority + " -> " + dto.getPriority()
                        + (dto.getRemarks() != null ? " (" + dto.getRemarks() + ")" : ""));

        return buildDetailResponse(saved, actor);
    }

    @Override
    @Transactional
    public ServiceRequestDto.DetailResponse resolveRequest(Long id, ServiceRequestDto.ResolveRequest dto) {
        User actor = getCurrentUserEntity();
        ServiceRequest sr = findRequest(id);

        if (actor.getRole() == Role.CUSTOMER) {
            throw new AccessDeniedBusinessException("Customers cannot resolve requests");
        }
        if (actor.getRole() == Role.SUPPORT_AGENT
                && (sr.getAssignedAgent() == null || !sr.getAssignedAgent().getId().equals(actor.getId()))) {
            throw new AccessDeniedBusinessException("Support agents can only resolve requests assigned to them");
        }

        RequestStatus oldStatus = sr.getStatus();
        transitionValidator.validateTransition(oldStatus, RequestStatus.RESOLVED);

        LocalDateTime now = LocalDateTime.now();
        sr.setStatus(RequestStatus.RESOLVED);
        sr.setResolutionNotes(dto.getResolutionNotes().trim());
        sr.setResolvedAt(now);
        if (sr.getFirstResponseAt() == null) {
            sr.setFirstResponseAt(now);
        }

        ServiceRequest saved = requestRepository.save(sr);
        recordHistory(saved, oldStatus, RequestStatus.RESOLVED, actor, "Resolved: " + dto.getResolutionNotes().trim());

        notificationService.notifyUser(
                saved.getCustomer(),
                "Request Resolved: " + saved.getRequestNumber(),
                "Your request \"" + saved.getTitle() + "\" has been resolved. You may submit feedback or reopen if needed.",
                NotificationType.REQUEST_RESOLVED,
                saved
        );
        auditLogService.record(actor, "REQUEST_RESOLVED", "SERVICE_REQUEST", saved.getId(),
                "Resolved " + saved.getRequestNumber());
        return buildDetailResponse(saved, actor);
    }

    @Override
    @Transactional
    public ServiceRequestDto.DetailResponse reopenRequest(Long id, ServiceRequestDto.ReopenRequest dto) {
        User actor = getCurrentUserEntity();
        ServiceRequest sr = findRequest(id);

        if (actor.getRole() == Role.SUPPORT_AGENT) {
            throw new AccessDeniedBusinessException("Support agents cannot reopen resolved tickets on behalf of customers");
        }
        if (actor.getRole() == Role.CUSTOMER && !sr.getCustomer().getId().equals(actor.getId())) {
            throw new AccessDeniedBusinessException("You can only reopen your own resolved requests");
        }
        if (sr.getStatus() != RequestStatus.RESOLVED) {
            throw new BusinessRuleException("Only RESOLVED requests can be reopened");
        }
        if (sr.getResolvedAt() != null
                && sr.getResolvedAt().plusDays(maxReopenWindowDays).isBefore(LocalDateTime.now())) {
            throw new BusinessRuleException("Reopen window (" + maxReopenWindowDays + " days) has expired");
        }

        RequestStatus oldStatus = sr.getStatus();
        RequestStatus nextStatus = sr.getAssignedAgent() != null ? RequestStatus.IN_PROGRESS : RequestStatus.OPEN;
        sr.setStatus(nextStatus);
        sr.setReopenCount((sr.getReopenCount() != null ? sr.getReopenCount() : 0) + 1);
        sr.setResolvedAt(null);

        ServiceRequest saved = requestRepository.save(sr);
        recordHistory(saved, oldStatus, nextStatus, actor, "Reopened: " + dto.getReason().trim());

        if (saved.getAssignedAgent() != null) {
            notificationService.notifyUser(
                    saved.getAssignedAgent(),
                    "Request Reopened: " + saved.getRequestNumber(),
                    actor.getFullName() + " reopened this request: " + dto.getReason().trim(),
                    NotificationType.REQUEST_REOPENED,
                    saved
            );
        }
        notificationService.notifyAdmins(
                "Request Reopened: " + saved.getRequestNumber(),
                actor.getFullName() + " reopened " + saved.getRequestNumber(),
                NotificationType.REQUEST_REOPENED,
                saved
        );
        auditLogService.record(actor, "REQUEST_REOPENED", "SERVICE_REQUEST", saved.getId(),
                "Reopened " + saved.getRequestNumber() + ": " + dto.getReason().trim());

        return buildDetailResponse(saved, actor);
    }

    @Override
    @Transactional
    public ServiceRequestDto.DetailResponse escalateRequest(Long id) {
        User actor = getCurrentUserEntity();
        if (actor.getRole() != Role.ADMIN) {
            throw new AccessDeniedBusinessException("Only administrators can escalate requests");
        }
        ServiceRequest sr = findRequest(id);
        sr.setEscalated(true);
        if (sr.getPriority() != Priority.CRITICAL) {
            sr.setPriority(Priority.HIGH);
        }
        ServiceRequest saved = requestRepository.save(sr);
        if (saved.getAssignedAgent() != null) {
            notificationService.notifyUser(
                    saved.getAssignedAgent(),
                    "Request Escalated: " + saved.getRequestNumber(),
                    "Admin escalated \"" + saved.getTitle() + "\" for urgent attention.",
                    NotificationType.SLA_APPROACHING,
                    saved
            );
        }
        auditLogService.record(actor, "REQUEST_ESCALATED", "SERVICE_REQUEST", saved.getId(),
                "Escalated " + saved.getRequestNumber());
        return buildDetailResponse(saved, actor);
    }

    @Override
    @Transactional
    public void archiveOrDeleteRequest(Long id) {
        User actor = getCurrentUserEntity();
        if (actor.getRole() != Role.ADMIN) {
            throw new AccessDeniedBusinessException("Only administrators can archive requests");
        }
        ServiceRequest sr = findRequest(id);
        RequestStatus oldStatus = sr.getStatus();
        sr.setStatus(RequestStatus.ARCHIVED);
        requestRepository.save(sr);
        recordHistory(sr, oldStatus, RequestStatus.ARCHIVED, actor, "Archived by administrator");
        auditLogService.record(actor, "REQUEST_ARCHIVED", "SERVICE_REQUEST", sr.getId(),
                "Archived " + sr.getRequestNumber());
    }

    @Override
    @Transactional
    public ServiceRequestDto.CommentResponse addComment(Long id, ServiceRequestDto.CreateCommentRequest dto) {
        User actor = getCurrentUserEntity();
        ServiceRequest sr = findRequest(id);
        enforceViewAccess(sr, actor);

        if (dto.isInternalNote() && actor.getRole() == Role.CUSTOMER) {
            throw new AccessDeniedBusinessException("Customers cannot create internal notes");
        }

        RequestComment comment = new RequestComment();
        comment.setRequest(sr);
        comment.setUser(actor);
        comment.setComment(dto.getComment().trim());
        comment.setInternalNote(dto.isInternalNote());
        RequestComment saved = commentRepository.save(comment);

        if (!dto.isInternalNote() && actor.getRole() != Role.CUSTOMER && sr.getFirstResponseAt() == null) {
            sr.setFirstResponseAt(LocalDateTime.now());
            requestRepository.save(sr);
        }

        if (!dto.isInternalNote()) {
            if (actor.getRole() == Role.CUSTOMER && sr.getAssignedAgent() != null) {
                notificationService.notifyUser(
                        sr.getAssignedAgent(),
                        "Customer Reply: " + sr.getRequestNumber(),
                        actor.getFullName() + " added a comment on " + sr.getRequestNumber(),
                        NotificationType.COMMENT_ADDED,
                        sr
                );
            } else if (actor.getRole() != Role.CUSTOMER) {
                notificationService.notifyUser(
                        sr.getCustomer(),
                        "Support Update: " + sr.getRequestNumber(),
                        actor.getFullName() + " posted an update on your service request.",
                        NotificationType.COMMENT_ADDED,
                        sr
                );
            }
        }

        auditLogService.record(actor, dto.isInternalNote() ? "INTERNAL_NOTE_ADDED" : "COMMENT_ADDED",
                "SERVICE_REQUEST", sr.getId(), "Added comment on " + sr.getRequestNumber());
        return mapper.toCommentResponse(saved);
    }

    @Override
    @Transactional
    public ServiceRequestDto.AttachmentResponse uploadAttachment(Long id, MultipartFile file) {
        User actor = getCurrentUserEntity();
        ServiceRequest sr = findRequest(id);
        enforceViewAccess(sr, actor);

        FileStorageService.StoredFile stored = fileStorageService.store(file, "requests/" + sr.getId());
        RequestAttachment attachment = new RequestAttachment();
        attachment.setRequest(sr);
        attachment.setUploadedBy(actor);
        attachment.setFileName(stored.originalFileName());
        attachment.setStoredFileName(stored.storedFileName());
        attachment.setFilePath(stored.relativePath());
        attachment.setContentType(stored.contentType());
        attachment.setFileSize(stored.fileSize());

        RequestAttachment saved = attachmentRepository.save(attachment);
        auditLogService.record(actor, "ATTACHMENT_UPLOADED", "SERVICE_REQUEST", sr.getId(),
                "Uploaded " + saved.getFileName() + " to " + sr.getRequestNumber());
        return mapper.toAttachmentResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public LoadedAttachment downloadAttachment(Long requestId, Long attachmentId) {
        User actor = getCurrentUserEntity();
        ServiceRequest sr = findRequest(requestId);
        enforceViewAccess(sr, actor);

        RequestAttachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Attachment not found"));
        if (!attachment.getRequest().getId().equals(requestId)) {
            throw new ResourceNotFoundException("Attachment does not belong to this service request");
        }
        return new LoadedAttachment(
                attachment.getFileName(),
                attachment.getContentType(),
                fileStorageService.loadAsResource(attachment.getFilePath())
        );
    }

    @Override
    @Transactional
    public ServiceRequestDto.FeedbackResponse submitFeedback(Long id, ServiceRequestDto.CreateFeedbackRequest dto) {
        User actor = getCurrentUserEntity();
        ServiceRequest sr = findRequest(id);
        if (!sr.getCustomer().getId().equals(actor.getId())) {
            throw new AccessDeniedBusinessException("Only the requesting customer can submit feedback");
        }
        if (sr.getStatus() != RequestStatus.RESOLVED && sr.getStatus() != RequestStatus.CLOSED) {
            throw new BusinessRuleException("Feedback can only be submitted after the request is RESOLVED or CLOSED");
        }
        if (feedbackRepository.existsByRequestId(sr.getId())) {
            throw new DuplicateResourceException("Feedback has already been submitted for this request");
        }

        Feedback feedback = new Feedback();
        feedback.setRequest(sr);
        feedback.setCustomer(actor);
        feedback.setRating(dto.getRating());
        feedback.setComments(dto.getComments() != null ? dto.getComments().trim() : null);
        Feedback saved = feedbackRepository.save(feedback);

        auditLogService.record(actor, "FEEDBACK_SUBMITTED", "SERVICE_REQUEST", sr.getId(),
                "Rating " + saved.getRating() + "/5 on " + sr.getRequestNumber());
        return mapper.toFeedbackResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] exportRequestsCsv(String search, RequestStatus status, Priority priority, Long categoryId,
                                    Long assignedAgentId, LocalDate fromDate, LocalDate toDate, boolean overdueOnly) {
        CustomUserDetails current = securityUtils.getCurrentUser();
        Specification<ServiceRequest> spec = buildFilterSpec(
                current, search, status, priority, categoryId, assignedAgentId, fromDate, toDate, overdueOnly);
        List<ServiceRequest> list = requestRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "createdAt"));

        StringBuilder sb = new StringBuilder();
        sb.append("Request Number,Title,Status,Priority,Category,Customer,Assigned Agent,SLA Deadline,Overdue,Created At\n");
        for (ServiceRequest sr : list) {
            sb.append(csvCell(sr.getRequestNumber())).append(',')
              .append(csvCell(sr.getTitle())).append(',')
              .append(csvCell(sr.getStatus().name())).append(',')
              .append(csvCell(sr.getPriority().name())).append(',')
              .append(csvCell(sr.getCategory().getName())).append(',')
              .append(csvCell(sr.getCustomer().getFullName())).append(',')
              .append(csvCell(sr.getAssignedAgent() != null ? sr.getAssignedAgent().getFullName() : "Unassigned")).append(',')
              .append(csvCell(sr.getSlaDeadline() != null ? sr.getSlaDeadline().toString() : "")).append(',')
              .append(csvCell(Boolean.toString(mapper.isOverdue(sr)))).append(',')
              .append(csvCell(sr.getCreatedAt() != null ? sr.getCreatedAt().toString() : ""))
              .append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String csvCell(String value) {
        if (value == null) {
            return "\"\"";
        }
        String sanitized = value;
        if (!sanitized.isEmpty() && "=+-@".indexOf(sanitized.charAt(0)) >= 0) {
            sanitized = "'" + sanitized;
        }
        return "\"" + sanitized.replace("\"", "\"\"") + "\"";
    }

    private Specification<ServiceRequest> buildFilterSpec(
            CustomUserDetails current,
            String search,
            RequestStatus status,
            Priority priority,
            Long categoryId,
            Long assignedAgentId,
            LocalDate fromDate,
            LocalDate toDate,
            boolean overdueOnly) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (current.getRole() == Role.CUSTOMER) {
                predicates.add(cb.equal(root.get("customer").get("id"), current.getId()));
            } else if (current.getRole() == Role.SUPPORT_AGENT) {
                predicates.add(cb.or(
                        cb.equal(root.get("assignedAgent").get("id"), current.getId()),
                        cb.isNull(root.get("assignedAgent"))
                ));
            }

            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("requestNumber")), pattern),
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern)
                ));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            } else {
                predicates.add(cb.notEqual(root.get("status"), RequestStatus.ARCHIVED));
            }
            if (priority != null) {
                predicates.add(cb.equal(root.get("priority"), priority));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            if (assignedAgentId != null) {
                if (assignedAgentId == 0L) {
                    predicates.add(cb.isNull(root.get("assignedAgent")));
                } else {
                    predicates.add(cb.equal(root.get("assignedAgent").get("id"), assignedAgentId));
                }
            }
            if (fromDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), fromDate.atStartOfDay()));
            }
            if (toDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), toDate.plusDays(1).atStartOfDay()));
            }
            if (overdueOnly) {
                predicates.add(cb.lessThan(root.get("slaDeadline"), LocalDateTime.now()));
                predicates.add(root.get("status").in(
                        RequestStatus.NEW, RequestStatus.OPEN, RequestStatus.ASSIGNED,
                        RequestStatus.IN_PROGRESS, RequestStatus.ON_HOLD));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private ServiceRequestDto.DetailResponse buildDetailResponse(ServiceRequest sr, User actor) {
        List<RequestComment> comments = actor.getRole() == Role.CUSTOMER
                ? commentRepository.findByRequestIdAndInternalNoteFalseOrderByCreatedAtAsc(sr.getId())
                : commentRepository.findByRequestIdOrderByCreatedAtAsc(sr.getId());
        List<RequestAttachment> attachments = attachmentRepository.findByRequestIdOrderByCreatedAtDesc(sr.getId());
        List<RequestStatusHistory> history = historyRepository.findByRequestIdOrderByChangedAtAsc(sr.getId());
        Feedback feedback = feedbackRepository.findByRequestId(sr.getId()).orElse(null);
        return mapper.toRequestDetail(sr, comments, attachments, history, feedback);
    }

    private void enforceViewAccess(ServiceRequest sr, User actor) {
        if (actor.getRole() == Role.ADMIN) {
            return;
        }
        if (actor.getRole() == Role.CUSTOMER) {
            if (!sr.getCustomer().getId().equals(actor.getId())) {
                throw new AccessDeniedBusinessException("You do not have permission to view this service request");
            }
            return;
        }
        if (actor.getRole() == Role.SUPPORT_AGENT) {
            if (sr.getAssignedAgent() != null && !sr.getAssignedAgent().getId().equals(actor.getId())) {
                throw new AccessDeniedBusinessException("This request is assigned to another support agent");
            }
        }
    }

    private synchronized String generateUniqueRequestNumber() {
        String prefix = "SR-" + Year.now().getValue() + "-";
        String maxExisting = requestRepository.findMaxRequestNumberWithPrefix(prefix);
        int nextSeq = 1;
        if (maxExisting != null && maxExisting.startsWith(prefix)) {
            try {
                nextSeq = Integer.parseInt(maxExisting.substring(prefix.length())) + 1;
            } catch (NumberFormatException ignored) {
                nextSeq = 1;
            }
        }
        return String.format("%s%05d", prefix, nextSeq);
    }

    private Priority resolveInitialPriority(Priority requested, Category category) {
        if (requested != null) {
            return requested;
        }
        if (category.getDefaultSlaPolicy() != null) {
            return category.getDefaultSlaPolicy().getPriority();
        }
        return Priority.MEDIUM;
    }

    private SlaDurations resolveSlaDurations(Priority priority, Category category) {
        return slaPolicyRepository.findByPriorityAndActiveTrue(priority)
                .map(p -> new SlaDurations(p.getResponseTimeMinutes(), p.getResolutionTimeMinutes()))
                .orElseGet(() -> {
                    if (category.getDefaultSlaPolicy() != null && Boolean.TRUE.equals(category.getDefaultSlaPolicy().getActive())) {
                        return new SlaDurations(
                                category.getDefaultSlaPolicy().getResponseTimeMinutes(),
                                category.getDefaultSlaPolicy().getResolutionTimeMinutes());
                    }
                    return switch (priority) {
                        case CRITICAL -> new SlaDurations(15, 240);
                        case HIGH -> new SlaDurations(60, 480);
                        case MEDIUM -> new SlaDurations(240, 1440);
                        case LOW -> new SlaDurations(480, 4320);
                    };
                });
    }

    private void recordHistory(ServiceRequest sr, RequestStatus oldStatus, RequestStatus newStatus, User changedBy, String remarks) {
        RequestStatusHistory history = new RequestStatusHistory();
        history.setRequest(sr);
        history.setOldStatus(oldStatus);
        history.setNewStatus(newStatus);
        history.setChangedBy(changedBy);
        history.setRemarks(remarks != null && remarks.length() > 500 ? remarks.substring(0, 500) : remarks);
        historyRepository.save(history);
    }

    private ServiceRequest findRequest(Long id) {
        return requestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Service request not found with id: " + id));
    }

    private User getCurrentUserEntity() {
        return userRepository.findById(securityUtils.getCurrentUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }

    private record SlaDurations(int responseMinutes, int resolutionMinutes) {}
}
