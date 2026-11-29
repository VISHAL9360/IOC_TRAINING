package com.srms.service.impl;

import com.srms.dto.NotificationDto;
import com.srms.dto.PageResponse;
import com.srms.entity.Notification;
import com.srms.entity.ServiceRequest;
import com.srms.entity.User;
import com.srms.enums.AccountStatus;
import com.srms.enums.NotificationType;
import com.srms.enums.Role;
import com.srms.exception.AccessDeniedBusinessException;
import com.srms.exception.ResourceNotFoundException;
import com.srms.mapper.EntityMapper;
import com.srms.repository.NotificationRepository;
import com.srms.repository.UserRepository;
import com.srms.security.SecurityUtils;
import com.srms.service.NotificationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final SecurityUtils securityUtils;
    private final EntityMapper mapper;

    public NotificationServiceImpl(
            NotificationRepository notificationRepository,
            UserRepository userRepository,
            SecurityUtils securityUtils,
            EntityMapper mapper) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.securityUtils = securityUtils;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public void notifyUser(User user, String title, String message, NotificationType type, ServiceRequest relatedRequest) {
        if (user == null) {
            return;
        }
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setNotificationType(type);
        notification.setRelatedRequest(relatedRequest);
        notification.setIsRead(false);
        notificationRepository.save(notification);
    }

    @Override
    @Transactional
    public void notifyAdmins(String title, String message, NotificationType type, ServiceRequest relatedRequest) {
        List<User> admins = userRepository.findByRoleAndAccountStatusOrderByFullNameAsc(Role.ADMIN, AccountStatus.ACTIVE);
        for (User admin : admins) {
            notifyUser(admin, title, message, type, relatedRequest);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public boolean wasRecentlyNotified(Long userId, Long requestId, NotificationType type, int withinMinutes) {
        return notificationRepository.existsByUserIdAndRelatedRequestIdAndNotificationTypeAndCreatedAtAfter(
                userId, requestId, type, LocalDateTime.now().minusMinutes(withinMinutes));
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationDto.NotificationSummaryResponse getMyNotifications(int page, int size) {
        Long userId = securityUtils.getCurrentUserId();
        Page<Notification> result = notificationRepository.findByUserIdOrderByCreatedAtDesc(
                userId, PageRequest.of(page, size));
        long unread = notificationRepository.countByUserIdAndIsReadFalse(userId);

        PageResponse<NotificationDto.NotificationResponse> pageDto = new PageResponse<>(
                result.getContent().stream().map(mapper::toNotificationResponse).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.isLast()
        );
        NotificationDto.NotificationSummaryResponse summary = new NotificationDto.NotificationSummaryResponse();
        summary.setUnreadCount(unread);
        summary.setNotifications(pageDto);
        return summary;
    }

    @Override
    @Transactional
    public NotificationDto.NotificationResponse markAsRead(Long notificationId) {
        Long userId = securityUtils.getCurrentUserId();
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!notification.getUser().getId().equals(userId)) {
            throw new AccessDeniedBusinessException("Cannot modify another user's notification");
        }
        notification.setIsRead(true);
        return mapper.toNotificationResponse(notificationRepository.save(notification));
    }

    @Override
    @Transactional
    public int markAllAsRead() {
        return notificationRepository.markAllReadByUserId(securityUtils.getCurrentUserId());
    }
}
