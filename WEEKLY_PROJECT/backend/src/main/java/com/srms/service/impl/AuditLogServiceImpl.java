package com.srms.service.impl;

import com.srms.dto.AuditLogDto;
import com.srms.dto.PageResponse;
import com.srms.entity.AuditLog;
import com.srms.entity.User;
import com.srms.mapper.EntityMapper;
import com.srms.repository.AuditLogRepository;
import com.srms.service.AuditLogService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuditLogServiceImpl implements AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final EntityMapper mapper;

    public AuditLogServiceImpl(AuditLogRepository auditLogRepository, EntityMapper mapper) {
        this.auditLogRepository = auditLogRepository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public void record(User actor, String action, String entityType, Long entityId, String details) {
        AuditLog log = new AuditLog();
        log.setUser(actor);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDetails(details);
        auditLogRepository.save(log);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AuditLogDto> getAuditLogs(int page, int size) {
        Page<AuditLog> result = auditLogRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size));
        return toPageResponse(result);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AuditLogDto> getUserAuditLogs(Long userId, int page, int size) {
        Page<AuditLog> result = auditLogRepository.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(page, size));
        return toPageResponse(result);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLogDto> getEntityAuditLogs(String entityType, Long entityId) {
        return auditLogRepository.findByEntityTypeAndEntityIdOrderByCreatedAtDesc(entityType, entityId)
                .stream()
                .map(mapper::toAuditLogDto)
                .toList();
    }

    private PageResponse<AuditLogDto> toPageResponse(Page<AuditLog> page) {
        return new PageResponse<>(
                page.getContent().stream().map(mapper::toAuditLogDto).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast()
        );
    }
}
