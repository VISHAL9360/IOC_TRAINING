package com.srms.service;

import com.srms.dto.NotificationDto;
import com.srms.entity.ServiceRequest;
import com.srms.entity.User;
import com.srms.enums.NotificationType;

public interface NotificationService {
    void notifyUser(User user, String title, String message, NotificationType type, ServiceRequest relatedRequest);
    void notifyAdmins(String title, String message, NotificationType type, ServiceRequest relatedRequest);
    boolean wasRecentlyNotified(Long userId, Long requestId, NotificationType type, int withinMinutes);
    NotificationDto.NotificationSummaryResponse getMyNotifications(int page, int size);
    NotificationDto.NotificationResponse markAsRead(Long notificationId);
    int markAllAsRead();
}
