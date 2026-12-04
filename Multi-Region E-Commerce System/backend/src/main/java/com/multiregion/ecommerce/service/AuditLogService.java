package com.multiregion.ecommerce.service;

import com.multiregion.ecommerce.dto.AnalyticsDtos.AuditLogDto;
import com.multiregion.ecommerce.entity.AuditLog;
import com.multiregion.ecommerce.entity.User;
import com.multiregion.ecommerce.repository.AuditLogRepository;
import com.multiregion.ecommerce.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    public AuditLogService(AuditLogRepository auditLogRepository, UserRepository userRepository) {
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void log(Long userId, String action, String entityType, Long entityId, String details) {
        AuditLog entry = new AuditLog();
        if (userId != null) {
            User actor = userRepository.findById(userId).orElse(null);
            entry.setUser(actor);
        }
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setDetails(details);
        auditLogRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public List<AuditLogDto> listRecent(int limit) {
        return auditLogRepository.findRecentLogs().stream()
                .limit(limit)
                .map(log -> new AuditLogDto(
                        log.getId(),
                        log.getUser() != null ? log.getUser().getEmail() : "SYSTEM",
                        log.getAction(),
                        log.getEntityType(),
                        log.getEntityId(),
                        log.getDetails(),
                        log.getCreatedAt()))
                .toList();
    }
}
