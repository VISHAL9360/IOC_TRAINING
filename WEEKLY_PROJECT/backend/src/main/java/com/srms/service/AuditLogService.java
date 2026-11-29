package com.srms.service;

import com.srms.dto.AuditLogDto;
import com.srms.dto.PageResponse;
import com.srms.entity.User;

import java.util.List;

public interface AuditLogService {
    void record(User actor, String action, String entityType, Long entityId, String details);
    PageResponse<AuditLogDto> getAuditLogs(int page, int size);
    PageResponse<AuditLogDto> getUserAuditLogs(Long userId, int page, int size);
    List<AuditLogDto> getEntityAuditLogs(String entityType, Long entityId);
}
