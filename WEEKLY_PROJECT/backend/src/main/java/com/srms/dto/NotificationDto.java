package com.srms.dto;

import com.srms.enums.NotificationType;
import java.time.LocalDateTime;
import java.util.List;

public class NotificationDto {

    public static class NotificationResponse {
        private Long id;
        private String title;
        private String message;
        private NotificationType notificationType;
        private Long relatedRequestId;
        private String relatedRequestNumber;
        private boolean isRead;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public NotificationType getNotificationType() { return notificationType; }
        public void setNotificationType(NotificationType notificationType) { this.notificationType = notificationType; }
        public Long getRelatedRequestId() { return relatedRequestId; }
        public void setRelatedRequestId(Long relatedRequestId) { this.relatedRequestId = relatedRequestId; }
        public String getRelatedRequestNumber() { return relatedRequestNumber; }
        public void setRelatedRequestNumber(String relatedRequestNumber) { this.relatedRequestNumber = relatedRequestNumber; }
        public boolean isRead() { return isRead; }
        public void setRead(boolean read) { isRead = read; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public static class NotificationSummaryResponse {
        private long unreadCount;
        private PageResponse<NotificationResponse> notifications;

        public long getUnreadCount() { return unreadCount; }
        public void setUnreadCount(long unreadCount) { this.unreadCount = unreadCount; }
        public PageResponse<NotificationResponse> getNotifications() { return notifications; }
        public void setNotifications(PageResponse<NotificationResponse> notifications) { this.notifications = notifications; }
    }
}
