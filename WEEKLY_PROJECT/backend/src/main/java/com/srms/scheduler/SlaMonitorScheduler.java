package com.srms.scheduler;

import com.srms.entity.ServiceRequest;
import com.srms.enums.NotificationType;
import com.srms.repository.ServiceRequestRepository;
import com.srms.service.AuditLogService;
import com.srms.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class SlaMonitorScheduler {

    private static final Logger log = LoggerFactory.getLogger(SlaMonitorScheduler.class);
    private static final int ALERT_COOLDOWN_MINUTES = 180;

    private final ServiceRequestRepository requestRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final int warningThresholdMinutes;

    public SlaMonitorScheduler(
            ServiceRequestRepository requestRepository,
            NotificationService notificationService,
            AuditLogService auditLogService,
            @Value("${app.sla.warning-threshold-minutes:60}") int warningThresholdMinutes) {
        this.requestRepository = requestRepository;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.warningThresholdMinutes = warningThresholdMinutes;
    }

    @Scheduled(fixedDelayString = "${app.sla.check-interval-ms:60000}")
    @Transactional
    public void monitorSlaDeadlines() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime warningCutoff = now.plusMinutes(warningThresholdMinutes);

        List<ServiceRequest> approaching = requestRepository.findApproachingSlaRequests(now, warningCutoff);
        for (ServiceRequest sr : approaching) {
            if (sr.getAssignedAgent() != null
                    && !notificationService.wasRecentlyNotified(
                            sr.getAssignedAgent().getId(), sr.getId(), NotificationType.SLA_APPROACHING, ALERT_COOLDOWN_MINUTES)) {
                notificationService.notifyUser(
                        sr.getAssignedAgent(),
                        "SLA Approaching: " + sr.getRequestNumber(),
                        "Request \"" + sr.getTitle() + "\" is due before " + sr.getSlaDeadline(),
                        NotificationType.SLA_APPROACHING,
                        sr
                );
            }
        }

        List<ServiceRequest> overdueList = requestRepository.findOverdueOpenRequests(now);
        for (ServiceRequest sr : overdueList) {
            if (!Boolean.TRUE.equals(sr.getEscalated())) {
                sr.setEscalated(true);
                requestRepository.save(sr);
                auditLogService.record(null, "SLA_AUTO_ESCALATED", "SERVICE_REQUEST", sr.getId(),
                        sr.getRequestNumber() + " breached SLA deadline at " + sr.getSlaDeadline());
                log.warn("Auto-escalated overdue request {}", sr.getRequestNumber());
            }

            if (sr.getAssignedAgent() != null
                    && !notificationService.wasRecentlyNotified(
                            sr.getAssignedAgent().getId(), sr.getId(), NotificationType.SLA_OVERDUE, ALERT_COOLDOWN_MINUTES)) {
                notificationService.notifyUser(
                        sr.getAssignedAgent(),
                        "SLA Overdue: " + sr.getRequestNumber(),
                        "Request \"" + sr.getTitle() + "\" has breached its SLA deadline.",
                        NotificationType.SLA_OVERDUE,
                        sr
                );
            }
        }
    }
}
