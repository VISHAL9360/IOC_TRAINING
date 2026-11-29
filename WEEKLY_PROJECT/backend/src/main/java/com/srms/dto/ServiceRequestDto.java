package com.srms.dto;

import com.srms.enums.Priority;
import com.srms.enums.RequestStatus;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;
import java.util.List;

public class ServiceRequestDto {

    public static class CreateRequest {
        @NotBlank(message = "Title is required")
        @Size(min = 5, max = 200, message = "Title must be between 5 and 200 characters")
        private String title;

        @NotBlank(message = "Description is required")
        @Size(min = 10, max = 5000, message = "Description must be at least 10 characters")
        private String description;

        @NotNull(message = "Category is required")
        private Long categoryId;

        private Long subcategoryId;

        private Priority priority;

        @Size(max = 180)
        private String location;

        @Size(max = 2000)
        private String additionalInfo;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public Long getCategoryId() { return categoryId; }
        public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
        public Long getSubcategoryId() { return subcategoryId; }
        public void setSubcategoryId(Long subcategoryId) { this.subcategoryId = subcategoryId; }
        public Priority getPriority() { return priority; }
        public void setPriority(Priority priority) { this.priority = priority; }
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
        public String getAdditionalInfo() { return additionalInfo; }
        public void setAdditionalInfo(String additionalInfo) { this.additionalInfo = additionalInfo; }
    }

    public static class UpdateRequest {
        @NotBlank(message = "Title is required")
        @Size(min = 5, max = 200)
        private String title;

        @NotBlank(message = "Description is required")
        @Size(min = 10, max = 5000)
        private String description;

        @NotNull(message = "Category is required")
        private Long categoryId;

        private Long subcategoryId;

        @Size(max = 180)
        private String location;

        @Size(max = 2000)
        private String additionalInfo;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public Long getCategoryId() { return categoryId; }
        public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
        public Long getSubcategoryId() { return subcategoryId; }
        public void setSubcategoryId(Long subcategoryId) { this.subcategoryId = subcategoryId; }
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
        public String getAdditionalInfo() { return additionalInfo; }
        public void setAdditionalInfo(String additionalInfo) { this.additionalInfo = additionalInfo; }
    }

    public static class StatusUpdateRequest {
        @NotNull(message = "Target status is required")
        private RequestStatus status;

        @Size(max = 500)
        private String remarks;

        public RequestStatus getStatus() { return status; }
        public void setStatus(RequestStatus status) { this.status = status; }
        public String getRemarks() { return remarks; }
        public void setRemarks(String remarks) { this.remarks = remarks; }
    }

    public static class AssignAgentRequest {
        @NotNull(message = "Agent ID is required")
        private Long agentId;

        @Size(max = 500)
        private String remarks;

        public Long getAgentId() { return agentId; }
        public void setAgentId(Long agentId) { this.agentId = agentId; }
        public String getRemarks() { return remarks; }
        public void setRemarks(String remarks) { this.remarks = remarks; }
    }

    public static class PriorityUpdateRequest {
        @NotNull(message = "Priority is required")
        private Priority priority;

        @Size(max = 500)
        private String remarks;

        public Priority getPriority() { return priority; }
        public void setPriority(Priority priority) { this.priority = priority; }
        public String getRemarks() { return remarks; }
        public void setRemarks(String remarks) { this.remarks = remarks; }
    }

    public static class ResolveRequest {
        @NotBlank(message = "Resolution notes are required")
        @Size(min = 5, max = 3000)
        private String resolutionNotes;

        public String getResolutionNotes() { return resolutionNotes; }
        public void setResolutionNotes(String resolutionNotes) { this.resolutionNotes = resolutionNotes; }
    }

    public static class ReopenRequest {
        @NotBlank(message = "Reason for reopening is required")
        @Size(min = 5, max = 500)
        private String reason;

        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }

    public static class CreateCommentRequest {
        @NotBlank(message = "Comment cannot be empty")
        @Size(max = 3000)
        private String comment;

        private boolean internalNote = false;

        public String getComment() { return comment; }
        public void setComment(String comment) { this.comment = comment; }
        public boolean isInternalNote() { return internalNote; }
        public void setInternalNote(boolean internalNote) { this.internalNote = internalNote; }
    }

    public static class CreateFeedbackRequest {
        @NotNull(message = "Rating is required")
        @Min(value = 1, message = "Rating must be at least 1")
        @Max(value = 5, message = "Rating must be at most 5")
        private Integer rating;

        @Size(max = 2000)
        private String comments;

        public Integer getRating() { return rating; }
        public void setRating(Integer rating) { this.rating = rating; }
        public String getComments() { return comments; }
        public void setComments(String comments) { this.comments = comments; }
    }

    public static class CommentResponse {
        private Long id;
        private Long userId;
        private String authorName;
        private String authorRole;
        private String comment;
        private boolean internalNote;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public String getAuthorName() { return authorName; }
        public void setAuthorName(String authorName) { this.authorName = authorName; }
        public String getAuthorRole() { return authorRole; }
        public void setAuthorRole(String authorRole) { this.authorRole = authorRole; }
        public String getComment() { return comment; }
        public void setComment(String comment) { this.comment = comment; }
        public boolean isInternalNote() { return internalNote; }
        public void setInternalNote(boolean internalNote) { this.internalNote = internalNote; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public static class AttachmentResponse {
        private Long id;
        private String fileName;
        private String contentType;
        private Long fileSize;
        private String uploadedByName;
        private LocalDateTime createdAt;
        private String downloadUrl;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getFileName() { return fileName; }
        public void setFileName(String fileName) { this.fileName = fileName; }
        public String getContentType() { return contentType; }
        public void setContentType(String contentType) { this.contentType = contentType; }
        public Long getFileSize() { return fileSize; }
        public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
        public String getUploadedByName() { return uploadedByName; }
        public void setUploadedByName(String uploadedByName) { this.uploadedByName = uploadedByName; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
        public String getDownloadUrl() { return downloadUrl; }
        public void setDownloadUrl(String downloadUrl) { this.downloadUrl = downloadUrl; }
    }

    public static class StatusHistoryResponse {
        private Long id;
        private RequestStatus oldStatus;
        private RequestStatus newStatus;
        private String changedByName;
        private String changedByRole;
        private String remarks;
        private LocalDateTime changedAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public RequestStatus getOldStatus() { return oldStatus; }
        public void setOldStatus(RequestStatus oldStatus) { this.oldStatus = oldStatus; }
        public RequestStatus getNewStatus() { return newStatus; }
        public void setNewStatus(RequestStatus newStatus) { this.newStatus = newStatus; }
        public String getChangedByName() { return changedByName; }
        public void setChangedByName(String changedByName) { this.changedByName = changedByName; }
        public String getChangedByRole() { return changedByRole; }
        public void setChangedByRole(String changedByRole) { this.changedByRole = changedByRole; }
        public String getRemarks() { return remarks; }
        public void setRemarks(String remarks) { this.remarks = remarks; }
        public LocalDateTime getChangedAt() { return changedAt; }
        public void setChangedAt(LocalDateTime changedAt) { this.changedAt = changedAt; }
    }

    public static class FeedbackResponse {
        private Long id;
        private Integer rating;
        private String comments;
        private String customerName;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Integer getRating() { return rating; }
        public void setRating(Integer rating) { this.rating = rating; }
        public String getComments() { return comments; }
        public void setComments(String comments) { this.comments = comments; }
        public String getCustomerName() { return customerName; }
        public void setCustomerName(String customerName) { this.customerName = customerName; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public static class SummaryResponse {
        private Long id;
        private String requestNumber;
        private String title;
        private Priority priority;
        private RequestStatus status;
        private Long categoryId;
        private String categoryName;
        private String subcategoryName;
        private Long customerId;
        private String customerName;
        private Long assignedAgentId;
        private String assignedAgentName;
        private boolean overdue;
        private boolean escalated;
        private LocalDateTime slaDeadline;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getRequestNumber() { return requestNumber; }
        public void setRequestNumber(String requestNumber) { this.requestNumber = requestNumber; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public Priority getPriority() { return priority; }
        public void setPriority(Priority priority) { this.priority = priority; }
        public RequestStatus getStatus() { return status; }
        public void setStatus(RequestStatus status) { this.status = status; }
        public Long getCategoryId() { return categoryId; }
        public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
        public String getCategoryName() { return categoryName; }
        public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
        public String getSubcategoryName() { return subcategoryName; }
        public void setSubcategoryName(String subcategoryName) { this.subcategoryName = subcategoryName; }
        public Long getCustomerId() { return customerId; }
        public void setCustomerId(Long customerId) { this.customerId = customerId; }
        public String getCustomerName() { return customerName; }
        public void setCustomerName(String customerName) { this.customerName = customerName; }
        public Long getAssignedAgentId() { return assignedAgentId; }
        public void setAssignedAgentId(Long assignedAgentId) { this.assignedAgentId = assignedAgentId; }
        public String getAssignedAgentName() { return assignedAgentName; }
        public void setAssignedAgentName(String assignedAgentName) { this.assignedAgentName = assignedAgentName; }
        public boolean isOverdue() { return overdue; }
        public void setOverdue(boolean overdue) { this.overdue = overdue; }
        public boolean isEscalated() { return escalated; }
        public void setEscalated(boolean escalated) { this.escalated = escalated; }
        public LocalDateTime getSlaDeadline() { return slaDeadline; }
        public void setSlaDeadline(LocalDateTime slaDeadline) { this.slaDeadline = slaDeadline; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
        public LocalDateTime getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    }

    public static class DetailResponse extends SummaryResponse {
        private String description;
        private String customerEmail;
        private String customerPhone;
        private String assignedAgentEmail;
        private Long subcategoryId;
        private String location;
        private String additionalInfo;
        private String resolutionNotes;
        private Integer reopenCount;
        private LocalDateTime responseSlaDeadline;
        private LocalDateTime firstResponseAt;
        private LocalDateTime resolvedAt;
        private LocalDateTime closedAt;
        private boolean eligibleForReopen;
        private List<CommentResponse> comments;
        private List<AttachmentResponse> attachments;
        private List<StatusHistoryResponse> statusHistory;
        private FeedbackResponse feedback;

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getCustomerEmail() { return customerEmail; }
        public void setCustomerEmail(String customerEmail) { this.customerEmail = customerEmail; }
        public String getCustomerPhone() { return customerPhone; }
        public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone; }
        public String getAssignedAgentEmail() { return assignedAgentEmail; }
        public void setAssignedAgentEmail(String assignedAgentEmail) { this.assignedAgentEmail = assignedAgentEmail; }
        public Long getSubcategoryId() { return subcategoryId; }
        public void setSubcategoryId(Long subcategoryId) { this.subcategoryId = subcategoryId; }
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
        public String getAdditionalInfo() { return additionalInfo; }
        public void setAdditionalInfo(String additionalInfo) { this.additionalInfo = additionalInfo; }
        public String getResolutionNotes() { return resolutionNotes; }
        public void setResolutionNotes(String resolutionNotes) { this.resolutionNotes = resolutionNotes; }
        public Integer getReopenCount() { return reopenCount; }
        public void setReopenCount(Integer reopenCount) { this.reopenCount = reopenCount; }
        public LocalDateTime getResponseSlaDeadline() { return responseSlaDeadline; }
        public void setResponseSlaDeadline(LocalDateTime responseSlaDeadline) { this.responseSlaDeadline = responseSlaDeadline; }
        public LocalDateTime getFirstResponseAt() { return firstResponseAt; }
        public void setFirstResponseAt(LocalDateTime firstResponseAt) { this.firstResponseAt = firstResponseAt; }
        public LocalDateTime getResolvedAt() { return resolvedAt; }
        public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }
        public LocalDateTime getClosedAt() { return closedAt; }
        public void setClosedAt(LocalDateTime closedAt) { this.closedAt = closedAt; }
        public boolean isEligibleForReopen() { return eligibleForReopen; }
        public void setEligibleForReopen(boolean eligibleForReopen) { this.eligibleForReopen = eligibleForReopen; }
        public List<CommentResponse> getComments() { return comments; }
        public void setComments(List<CommentResponse> comments) { this.comments = comments; }
        public List<AttachmentResponse> getAttachments() { return attachments; }
        public void setAttachments(List<AttachmentResponse> attachments) { this.attachments = attachments; }
        public List<StatusHistoryResponse> getStatusHistory() { return statusHistory; }
        public void setStatusHistory(List<StatusHistoryResponse> statusHistory) { this.statusHistory = statusHistory; }
        public FeedbackResponse getFeedback() { return feedback; }
        public void setFeedback(FeedbackResponse feedback) { this.feedback = feedback; }
    }
}
