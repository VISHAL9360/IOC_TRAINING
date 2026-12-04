package com.multiregion.ecommerce.controller;

import com.multiregion.ecommerce.dto.AnalyticsDtos.*;
import com.multiregion.ecommerce.service.AnalyticsService;
import com.multiregion.ecommerce.service.AuditLogService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@PreAuthorize("hasAnyRole('ADMIN', 'REGIONAL_MANAGER')")
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final AuditLogService auditLogService;

    public AnalyticsController(AnalyticsService analyticsService, AuditLogService auditLogService) {
        this.analyticsService = analyticsService;
        this.auditLogService = auditLogService;
    }

    @GetMapping("/analytics/dashboard")
    public ResponseEntity<AnalyticsDashboardDto> getDashboard() {
        return ResponseEntity.ok(analyticsService.getDashboard());
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<List<AuditLogDto>> listAuditLogs(@RequestParam(defaultValue = "25") int limit) {
        return ResponseEntity.ok(auditLogService.listRecent(Math.min(limit, 100)));
    }
}
