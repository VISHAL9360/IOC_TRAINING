package com.srms.service;

import com.srms.dto.ReportDto;

import java.time.LocalDate;

public interface ReportService {
    ReportDto.RequestsReportResponse getRequestsReport(LocalDate fromDate, LocalDate toDate);
    ReportDto.SlaReportResponse getSlaReport(LocalDate fromDate, LocalDate toDate);
    ReportDto.AgentsReportResponse getAgentsReport(LocalDate fromDate, LocalDate toDate);
    byte[] exportSummaryReportCsv(LocalDate fromDate, LocalDate toDate);
}
