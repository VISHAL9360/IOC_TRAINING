package com.srms.service;

import com.srms.dto.DashboardDto;

import java.time.LocalDate;

public interface DashboardService {
    DashboardDto.AdminDashboardResponse getAdminDashboard(LocalDate fromDate, LocalDate toDate);
    DashboardDto.AgentDashboardResponse getAgentDashboard();
    DashboardDto.CustomerDashboardResponse getCustomerDashboard();
}
