package com.srms.service.impl;

import com.srms.dto.DashboardDto;
import com.srms.dto.ReportDto;
import com.srms.entity.ServiceRequest;
import com.srms.enums.Priority;
import com.srms.enums.RequestStatus;
import com.srms.mapper.EntityMapper;
import com.srms.repository.FeedbackRepository;
import com.srms.repository.ServiceRequestRepository;
import com.srms.service.ReportService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReportServiceImpl implements ReportService {

    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final ServiceRequestRepository requestRepository;
    private final FeedbackRepository feedbackRepository;
    private final DashboardServiceImpl dashboardHelper;
    private final EntityMapper mapper;

    public ReportServiceImpl(
            ServiceRequestRepository requestRepository,
            FeedbackRepository feedbackRepository,
            DashboardServiceImpl dashboardHelper,
            EntityMapper mapper) {
        this.requestRepository = requestRepository;
        this.feedbackRepository = feedbackRepository;
        this.dashboardHelper = dashboardHelper;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public ReportDto.RequestsReportResponse getRequestsReport(LocalDate fromDate, LocalDate toDate) {
        List<ServiceRequest> list = loadFiltered(fromDate, toDate);

        long total = list.size();
        long resolved = list.stream().filter(sr -> sr.getStatus() == RequestStatus.RESOLVED).count();
        long closed = list.stream().filter(sr -> sr.getStatus() == RequestStatus.CLOSED).count();
        long open = total - resolved - closed;

        double avgResHours = list.stream()
                .filter(sr -> sr.getResolvedAt() != null)
                .mapToDouble(sr -> Duration.between(sr.getCreatedAt(), sr.getResolvedAt()).toMinutes() / 60.0)
                .average()
                .orElse(0.0);

        double avgFirstRespMin = list.stream()
                .filter(sr -> sr.getFirstResponseAt() != null)
                .mapToDouble(sr -> Duration.between(sr.getCreatedAt(), sr.getFirstResponseAt()).toMinutes())
                .average()
                .orElse(0.0);

        Double avgRating = feedbackRepository.findAverageRating();
        long feedbackCount = feedbackRepository.count();

        Map<String, List<ServiceRequest>> byMonth = list.stream()
                .collect(Collectors.groupingBy(sr -> sr.getCreatedAt().format(MONTH_FMT), TreeMap::new, Collectors.toList()));
        List<ReportDto.MonthlyVolumePoint> monthly = byMonth.entrySet().stream()
                .map(e -> {
                    long mTotal = e.getValue().size();
                    long mRes = e.getValue().stream()
                            .filter(sr -> sr.getStatus() == RequestStatus.RESOLVED || sr.getStatus() == RequestStatus.CLOSED)
                            .count();
                    long mOverdue = e.getValue().stream().filter(mapper::isOverdue).count();
                    return new ReportDto.MonthlyVolumePoint(e.getKey(), mTotal, mRes, mOverdue);
                })
                .toList();

        ReportDto.RequestsReportResponse resp = new ReportDto.RequestsReportResponse();
        resp.setTotalRequests(total);
        resp.setOpenRequests(open);
        resp.setResolvedRequests(resolved);
        resp.setClosedRequests(closed);
        resp.setAvgResolutionHours(round1(avgResHours));
        resp.setAvgFirstResponseMinutes(round1(avgFirstRespMin));
        resp.setAvgCustomerRating(avgRating != null ? round1(avgRating) : 0.0);
        resp.setFeedbackCount(feedbackCount);
        resp.setMonthlyVolume(monthly);
        resp.setByCategory(group(list, sr -> sr.getCategory().getName()));
        resp.setByPriority(group(list, sr -> sr.getPriority().name()));
        resp.setByStatus(group(list, sr -> sr.getStatus().name()));
        return resp;
    }

    @Override
    @Transactional(readOnly = true)
    public ReportDto.SlaReportResponse getSlaReport(LocalDate fromDate, LocalDate toDate) {
        List<ServiceRequest> list = loadFiltered(fromDate, toDate);
        long total = list.size();
        long within = list.stream().filter(sr -> !mapper.isOverdue(sr)).count();
        long breached = total - within;

        long firstRespEvaluated = list.stream().filter(sr -> sr.getResponseSlaDeadline() != null).count();
        long firstRespMet = list.stream()
                .filter(sr -> sr.getResponseSlaDeadline() != null)
                .filter(sr -> {
                    if (sr.getFirstResponseAt() != null) {
                        return !sr.getFirstResponseAt().isAfter(sr.getResponseSlaDeadline());
                    }
                    return !LocalDateTime.now().isAfter(sr.getResponseSlaDeadline());
                })
                .count();

        List<ReportDto.SlaPriorityBreakdown> breakdowns = new ArrayList<>();
        for (Priority p : Priority.values()) {
            List<ServiceRequest> pList = list.stream().filter(sr -> sr.getPriority() == p).toList();
            long pTotal = pList.size();
            long pWithin = pList.stream().filter(sr -> !mapper.isOverdue(sr)).count();
            ReportDto.SlaPriorityBreakdown b = new ReportDto.SlaPriorityBreakdown();
            b.setPriority(p.name());
            b.setTotal(pTotal);
            b.setWithinSla(pWithin);
            b.setBreached(pTotal - pWithin);
            b.setCompliancePercent(pTotal == 0 ? 100.0 : round1((pWithin * 100.0) / pTotal));
            breakdowns.add(b);
        }

        ReportDto.SlaReportResponse resp = new ReportDto.SlaReportResponse();
        resp.setTotalEvaluated(total);
        resp.setWithinSla(within);
        resp.setBreachedSla(breached);
        resp.setOverallCompliancePercent(total == 0 ? 100.0 : round1((within * 100.0) / total));
        resp.setFirstResponseCompliancePercent(firstRespEvaluated == 0 ? 100.0 : round1((firstRespMet * 100.0) / firstRespEvaluated));
        resp.setByPriority(breakdowns);
        return resp;
    }

    @Override
    @Transactional(readOnly = true)
    public ReportDto.AgentsReportResponse getAgentsReport(LocalDate fromDate, LocalDate toDate) {
        List<ServiceRequest> list = loadFiltered(fromDate, toDate);
        ReportDto.AgentsReportResponse resp = new ReportDto.AgentsReportResponse();
        resp.setAgents(dashboardHelper.buildAgentPerformance(list, LocalDateTime.now()));
        return resp;
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] exportSummaryReportCsv(LocalDate fromDate, LocalDate toDate) {
        ReportDto.RequestsReportResponse reqReport = getRequestsReport(fromDate, toDate);
        ReportDto.SlaReportResponse slaReport = getSlaReport(fromDate, toDate);
        ReportDto.AgentsReportResponse agentsReport = getAgentsReport(fromDate, toDate);

        StringBuilder sb = new StringBuilder();
        sb.append("SRMS ANALYTICS REPORT\n");
        sb.append("Total Requests,").append(reqReport.getTotalRequests()).append('\n');
        sb.append("Open Requests,").append(reqReport.getOpenRequests()).append('\n');
        sb.append("Resolved Requests,").append(reqReport.getResolvedRequests()).append('\n');
        sb.append("Closed Requests,").append(reqReport.getClosedRequests()).append('\n');
        sb.append("Avg Resolution Hours,").append(reqReport.getAvgResolutionHours()).append('\n');
        sb.append("Avg First Response Minutes,").append(reqReport.getAvgFirstResponseMinutes()).append('\n');
        sb.append("Overall SLA Compliance %,").append(slaReport.getOverallCompliancePercent()).append('\n');
        sb.append("Avg Customer Rating,").append(reqReport.getAvgCustomerRating()).append("\n\n");

        sb.append("AGENT PERFORMANCE\n");
        sb.append("Agent,Assigned,Resolved,Overdue,Avg Resolution Hours,SLA Compliance %\n");
        for (DashboardDto.AgentPerformancePoint a : agentsReport.getAgents()) {
            sb.append('"').append(a.getAgentName().replace("\"", "\"\"")).append("\",")
              .append(a.getAssignedCount()).append(',')
              .append(a.getResolvedCount()).append(',')
              .append(a.getOverdueCount()).append(',')
              .append(a.getAvgResolutionHours()).append(',')
              .append(a.getSlaCompliancePercent()).append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private List<ServiceRequest> loadFiltered(LocalDate fromDate, LocalDate toDate) {
        return requestRepository.findAll().stream()
                .filter(sr -> sr.getStatus() != RequestStatus.ARCHIVED)
                .filter(sr -> fromDate == null || !sr.getCreatedAt().toLocalDate().isBefore(fromDate))
                .filter(sr -> toDate == null || !sr.getCreatedAt().toLocalDate().isAfter(toDate))
                .toList();
    }

    private List<DashboardDto.ChartPoint> group(List<ServiceRequest> list, java.util.function.Function<ServiceRequest, String> fn) {
        Map<String, Long> map = list.stream().collect(Collectors.groupingBy(fn, LinkedHashMap::new, Collectors.counting()));
        return map.entrySet().stream().map(e -> new DashboardDto.ChartPoint(e.getKey(), e.getValue())).toList();
    }

    private double round1(double val) {
        return Math.round(val * 10.0) / 10.0;
    }
}
