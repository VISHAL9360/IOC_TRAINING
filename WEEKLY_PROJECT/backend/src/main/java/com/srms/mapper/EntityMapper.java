package com.srms.mapper;

import com.srms.dto.*;
import com.srms.entity.*;
import com.srms.enums.RequestStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class EntityMapper {

    private final int maxReopenWindowDays;

    public EntityMapper(@Value("${app.reopen.max-reopen-window-days:14}") int maxReopenWindowDays) {
        this.maxReopenWindowDays = maxReopenWindowDays;
    }

    public AuthDto.UserSummary toUserSummary(User user) {
        AuthDto.UserSummary dto = new AuthDto.UserSummary();
        dto.setId(user.getId());
        dto.setFullName(user.getFullName());
        dto.setEmail(user.getEmail());
        dto.setPhone(user.getPhone());
        dto.setRole(user.getRole());
        dto.setAccountStatus(user.getAccountStatus());
        dto.setCreatedAt(user.getCreatedAt());
        return dto;
    }

    public UserDto.UserResponse toUserResponse(User user, long assignedOpenCount) {
        UserDto.UserResponse dto = new UserDto.UserResponse();
        dto.setId(user.getId());
        dto.setFullName(user.getFullName());
        dto.setEmail(user.getEmail());
        dto.setPhone(user.getPhone());
        dto.setRole(user.getRole());
        dto.setAccountStatus(user.getAccountStatus());
        dto.setCreatedAt(user.getCreatedAt());
        dto.setUpdatedAt(user.getUpdatedAt());
        dto.setAssignedOpenCount(assignedOpenCount);
        return dto;
    }

    public CategoryDto.SubcategoryResponse toSubcategoryResponse(Subcategory sub) {
        CategoryDto.SubcategoryResponse dto = new CategoryDto.SubcategoryResponse();
        dto.setId(sub.getId());
        dto.setCategoryId(sub.getCategory().getId());
        dto.setName(sub.getName());
        dto.setDescription(sub.getDescription());
        dto.setActive(sub.getActive());
        return dto;
    }

    public CategoryDto.CategoryResponse toCategoryResponse(Category cat) {
        CategoryDto.CategoryResponse dto = new CategoryDto.CategoryResponse();
        dto.setId(cat.getId());
        dto.setName(cat.getName());
        dto.setDescription(cat.getDescription());
        dto.setActive(cat.getActive());
        if (cat.getDefaultSlaPolicy() != null) {
            dto.setDefaultSlaPolicyId(cat.getDefaultSlaPolicy().getId());
            dto.setDefaultSlaPriority(cat.getDefaultSlaPolicy().getPriority());
            dto.setDefaultResolutionMinutes(cat.getDefaultSlaPolicy().getResolutionTimeMinutes());
        }
        dto.setSubcategories(cat.getSubcategories().stream().map(this::toSubcategoryResponse).toList());
        dto.setCreatedAt(cat.getCreatedAt());
        return dto;
    }

    public CategoryDto.SlaPolicyResponse toSlaPolicyResponse(SlaPolicy policy) {
        CategoryDto.SlaPolicyResponse dto = new CategoryDto.SlaPolicyResponse();
        dto.setId(policy.getId());
        dto.setPriority(policy.getPriority());
        dto.setResponseTimeMinutes(policy.getResponseTimeMinutes());
        dto.setResolutionTimeMinutes(policy.getResolutionTimeMinutes());
        dto.setActive(policy.getActive());
        return dto;
    }

    public ServiceRequestDto.SummaryResponse toRequestSummary(ServiceRequest sr) {
        ServiceRequestDto.SummaryResponse dto = new ServiceRequestDto.SummaryResponse();
        populateSummaryFields(sr, dto);
        return dto;
    }

    public ServiceRequestDto.DetailResponse toRequestDetail(
            ServiceRequest sr,
            List<RequestComment> comments,
            List<RequestAttachment> attachments,
            List<RequestStatusHistory> history,
            Feedback feedback) {
        ServiceRequestDto.DetailResponse dto = new ServiceRequestDto.DetailResponse();
        populateSummaryFields(sr, dto);
        dto.setDescription(sr.getDescription());
        dto.setCustomerEmail(sr.getCustomer().getEmail());
        dto.setCustomerPhone(sr.getCustomer().getPhone());
        if (sr.getAssignedAgent() != null) {
            dto.setAssignedAgentEmail(sr.getAssignedAgent().getEmail());
        }
        if (sr.getSubcategory() != null) {
            dto.setSubcategoryId(sr.getSubcategory().getId());
        }
        dto.setLocation(sr.getLocation());
        dto.setAdditionalInfo(sr.getAdditionalInfo());
        dto.setResolutionNotes(sr.getResolutionNotes());
        dto.setReopenCount(sr.getReopenCount());
        dto.setResponseSlaDeadline(sr.getResponseSlaDeadline());
        dto.setFirstResponseAt(sr.getFirstResponseAt());
        dto.setResolvedAt(sr.getResolvedAt());
        dto.setClosedAt(sr.getClosedAt());
        dto.setEligibleForReopen(isEligibleForReopen(sr));
        dto.setComments(comments.stream().map(this::toCommentResponse).toList());
        dto.setAttachments(attachments.stream().map(this::toAttachmentResponse).toList());
        dto.setStatusHistory(history.stream().map(this::toStatusHistoryResponse).toList());
        if (feedback != null) {
            dto.setFeedback(toFeedbackResponse(feedback));
        }
        return dto;
    }

    public boolean isOverdue(ServiceRequest sr) {
        if (sr.getStatus() == RequestStatus.RESOLVED
                || sr.getStatus() == RequestStatus.CLOSED
                || sr.getStatus() == RequestStatus.ARCHIVED) {
            return sr.getResolvedAt() != null && sr.getSlaDeadline() != null
                    && sr.getResolvedAt().isAfter(sr.getSlaDeadline());
        }
        return sr.getSlaDeadline() != null && LocalDateTime.now().isAfter(sr.getSlaDeadline());
    }

    public boolean isEligibleForReopen(ServiceRequest sr) {
        if (sr.getStatus() != RequestStatus.RESOLVED) {
            return false;
        }
        if (sr.getResolvedAt() == null) {
            return true;
        }
        return sr.getResolvedAt().plusDays(maxReopenWindowDays).isAfter(LocalDateTime.now());
    }

    private void populateSummaryFields(ServiceRequest sr, ServiceRequestDto.SummaryResponse dto) {
        dto.setId(sr.getId());
        dto.setRequestNumber(sr.getRequestNumber());
        dto.setTitle(sr.getTitle());
        dto.setPriority(sr.getPriority());
        dto.setStatus(sr.getStatus());
        dto.setCategoryId(sr.getCategory().getId());
        dto.setCategoryName(sr.getCategory().getName());
        if (sr.getSubcategory() != null) {
            dto.setSubcategoryName(sr.getSubcategory().getName());
        }
        dto.setCustomerId(sr.getCustomer().getId());
        dto.setCustomerName(sr.getCustomer().getFullName());
        if (sr.getAssignedAgent() != null) {
            dto.setAssignedAgentId(sr.getAssignedAgent().getId());
            dto.setAssignedAgentName(sr.getAssignedAgent().getFullName());
        }
        dto.setOverdue(isOverdue(sr));
        dto.setEscalated(Boolean.TRUE.equals(sr.getEscalated()));
        dto.setSlaDeadline(sr.getSlaDeadline());
        dto.setCreatedAt(sr.getCreatedAt());
        dto.setUpdatedAt(sr.getUpdatedAt());
    }

    public ServiceRequestDto.CommentResponse toCommentResponse(RequestComment comment) {
        ServiceRequestDto.CommentResponse dto = new ServiceRequestDto.CommentResponse();
        dto.setId(comment.getId());
        dto.setUserId(comment.getUser().getId());
        dto.setAuthorName(comment.getUser().getFullName());
        dto.setAuthorRole(comment.getUser().getRole().name());
        dto.setComment(comment.getComment());
        dto.setInternalNote(Boolean.TRUE.equals(comment.getInternalNote()));
        dto.setCreatedAt(comment.getCreatedAt());
        return dto;
    }

    public ServiceRequestDto.AttachmentResponse toAttachmentResponse(RequestAttachment att) {
        ServiceRequestDto.AttachmentResponse dto = new ServiceRequestDto.AttachmentResponse();
        dto.setId(att.getId());
        dto.setFileName(att.getFileName());
        dto.setContentType(att.getContentType());
        dto.setFileSize(att.getFileSize());
        dto.setUploadedByName(att.getUploadedBy().getFullName());
        dto.setCreatedAt(att.getCreatedAt());
        dto.setDownloadUrl("/api/requests/" + att.getRequest().getId() + "/attachments/" + att.getId());
        return dto;
    }

    public ServiceRequestDto.StatusHistoryResponse toStatusHistoryResponse(RequestStatusHistory h) {
        ServiceRequestDto.StatusHistoryResponse dto = new ServiceRequestDto.StatusHistoryResponse();
        dto.setId(h.getId());
        dto.setOldStatus(h.getOldStatus());
        dto.setNewStatus(h.getNewStatus());
        dto.setChangedByName(h.getChangedBy().getFullName());
        dto.setChangedByRole(h.getChangedBy().getRole().name());
        dto.setRemarks(h.getRemarks());
        dto.setChangedAt(h.getChangedAt());
        return dto;
    }

    public ServiceRequestDto.FeedbackResponse toFeedbackResponse(Feedback f) {
        ServiceRequestDto.FeedbackResponse dto = new ServiceRequestDto.FeedbackResponse();
        dto.setId(f.getId());
        dto.setRating(f.getRating());
        dto.setComments(f.getComments());
        dto.setCustomerName(f.getCustomer().getFullName());
        dto.setCreatedAt(f.getCreatedAt());
        return dto;
    }

    public NotificationDto.NotificationResponse toNotificationResponse(Notification n) {
        NotificationDto.NotificationResponse dto = new NotificationDto.NotificationResponse();
        dto.setId(n.getId());
        dto.setTitle(n.getTitle());
        dto.setMessage(n.getMessage());
        dto.setNotificationType(n.getNotificationType());
        if (n.getRelatedRequest() != null) {
            dto.setRelatedRequestId(n.getRelatedRequest().getId());
            dto.setRelatedRequestNumber(n.getRelatedRequest().getRequestNumber());
        }
        dto.setRead(Boolean.TRUE.equals(n.getIsRead()));
        dto.setCreatedAt(n.getCreatedAt());
        return dto;
    }

    public AuditLogDto toAuditLogDto(AuditLog log) {
        AuditLogDto dto = new AuditLogDto();
        dto.setId(log.getId());
        if (log.getUser() != null) {
            dto.setUserId(log.getUser().getId());
            dto.setActorName(log.getUser().getFullName());
            dto.setActorEmail(log.getUser().getEmail());
        }
        dto.setAction(log.getAction());
        dto.setEntityType(log.getEntityType());
        dto.setEntityId(log.getEntityId());
        dto.setDetails(log.getDetails());
        dto.setCreatedAt(log.getCreatedAt());
        return dto;
    }
}
