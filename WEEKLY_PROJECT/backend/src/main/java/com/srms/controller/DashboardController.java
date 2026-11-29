package com.srms.controller;

import com.srms.dto.DashboardDto;
import com.srms.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/dashboard")
@Tag(name = "Dashboards", description = "Role-specific operational dashboard metrics")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Admin executive dashboard metrics and charts")
    public ResponseEntity<DashboardDto.AdminDashboardResponse> adminDashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        return ResponseEntity.ok(dashboardService.getAdminDashboard(fromDate, toDate));
    }

    @GetMapping("/agent")
    @PreAuthorize("hasAnyRole('SUPPORT_AGENT', 'ADMIN')")
    @Operation(summary = "Support agent workload and SLA queue")
    public ResponseEntity<DashboardDto.AgentDashboardResponse> agentDashboard() {
        return ResponseEntity.ok(dashboardService.getAgentDashboard());
    }

    @GetMapping("/customer")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Customer request overview and pending feedback")
    public ResponseEntity<DashboardDto.CustomerDashboardResponse> customerDashboard() {
        return ResponseEntity.ok(dashboardService.getCustomerDashboard());
    }
}
