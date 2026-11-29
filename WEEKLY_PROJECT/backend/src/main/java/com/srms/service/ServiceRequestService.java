package com.srms.service;

import com.srms.dto.PageResponse;
import com.srms.dto.ServiceRequestDto;
import com.srms.enums.Priority;
import com.srms.enums.RequestStatus;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

public interface ServiceRequestService {

    ServiceRequestDto.DetailResponse createRequest(ServiceRequestDto.CreateRequest request);

    PageResponse<ServiceRequestDto.SummaryResponse> getRequests(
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
            String sortDir
    );

    ServiceRequestDto.DetailResponse getRequestById(Long id);

    ServiceRequestDto.DetailResponse updateRequest(Long id, ServiceRequestDto.UpdateRequest request);

    ServiceRequestDto.DetailResponse updateStatus(Long id, ServiceRequestDto.StatusUpdateRequest request);

    ServiceRequestDto.DetailResponse assignAgent(Long id, ServiceRequestDto.AssignAgentRequest request);

    ServiceRequestDto.DetailResponse updatePriority(Long id, ServiceRequestDto.PriorityUpdateRequest request);

    ServiceRequestDto.DetailResponse resolveRequest(Long id, ServiceRequestDto.ResolveRequest request);

    ServiceRequestDto.DetailResponse reopenRequest(Long id, ServiceRequestDto.ReopenRequest request);

    ServiceRequestDto.DetailResponse escalateRequest(Long id);

    void archiveOrDeleteRequest(Long id);

    ServiceRequestDto.CommentResponse addComment(Long id, ServiceRequestDto.CreateCommentRequest request);

    ServiceRequestDto.AttachmentResponse uploadAttachment(Long id, MultipartFile file);

    LoadedAttachment downloadAttachment(Long requestId, Long attachmentId);

    ServiceRequestDto.FeedbackResponse submitFeedback(Long id, ServiceRequestDto.CreateFeedbackRequest request);

    byte[] exportRequestsCsv(String search, RequestStatus status, Priority priority, Long categoryId,
                             Long assignedAgentId, LocalDate fromDate, LocalDate toDate, boolean overdueOnly);

    record LoadedAttachment(String fileName, String contentType, Resource resource) {}
}
