package com.srms.service.impl;

import com.srms.dto.DashboardDto;
import com.srms.dto.ServiceRequestDto;
import com.srms.entity.ServiceRequest;
import com.srms.entity.User;
import com.srms.enums.AccountStatus;
import com.srms.enums.Priority;
import com.srms.enums.RequestStatus;
import com.srms.enums.Role;
import com.srms.mapper.EntityMapper;
import com.srms.repository.FeedbackRepository;
import com.srms.repository.ServiceRequestRepository;
import com.srms.repository.UserRepository;
import com.srms.security.SecurityUtils;
import com.srms.service.DashboardService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DashboardServiceImpl implements DashboardService {

    private static final Set<RequestStatus> OPEN_FAMILY = EnumSet.of(
            RequestStatus.NEW, RequestStatus.OPEN, RequestStatus.ASSIGNED, RequestStatus.ON_HOLD
    );
    private static final Set<RequestStatus> RESOLVED_FAMILY = EnumSet.of(
            RequestStatus.RESOLVED, RequestStatus.CLOSED
    );
    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("MMM dd");

    private final ServiceRequestRepository requestRepository;
    private final UserRepository userRepository;
    private final FeedbackRepository feedbackRepository;
    private final SecurityUtils securityUtils;
    private final EntityMapper mapper;

    public DashboardServiceImpl(
            ServiceRequestRepository requestRepository,
            UserRepository userRepository,
            FeedbackRepository feedbackRepository,
            SecurityUtils securityUtils,
            EntityMapper mapper) {
        this.requestRepository = requestRepository;
        this.userRepository = userRepository;
        this.feedbackRepository = feedbackRepository;
        this.securityUtils = securityUtils;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardDto.AdminDashboardResponse getAdminDashboard(LocalDate fromDate, LocalDate toDate) {
        List<ServiceRequest> all = requestRepository.findAll().stream()
                .filter(sr -> sr.getStatus() != RequestStatus.ARCHIVED)
                .filter(sr -> fromDate == null || !sr.getCreatedAt().toLocalDate().isBefore(fromDate))
                .filter(sr -> toDate == null || !sr.getCreatedAt().toLocalDate().isAfter(toDate))
                .toList();

        LocalDateTime now = LocalDateTime.now();

        long total = all.size();
        long open = all.stream().filter(sr -> OPEN_FAMILY.contains(sr.getStatus())).count();
        long inProgress = all.stream().filter(sr -> sr.getStatus() == RequestStatus.IN_PROGRESS).count();
        long resolved = all.stream().filter(sr -> RESOLVED_FAMILY.contains(sr.getStatus())).count();
        long overdue = all.stream().filter(sr -> !RESOLVED_FAMILY.contains(sr.getStatus())
                && sr.getSlaDeadline() != null && sr.getSlaDeadline().isBefore(now)).count();

        long customers = userRepository.countByRole(Role.CUSTOMER);
        long agents = userRepository.countByRoleAndAccountStatus(Role.SUPPORT_AGENT, AccountStatus.ACTIVE);

        long slaCompliant = all.stream().filter(sr -> !mapper.isOverdue(sr)).count();
        double slaPercent = total == 0 ? 100.0 : Math.round((slaCompliant * 1000.0) / total) / 10.0;

        DashboardDto.AdminDashboardResponse resp = new DashboardDto.AdminDashboardResponse();
        resp.setTotalRequests(total);
        resp.setOpenRequests(open);
        resp.setInProgressRequests(inProgress);
        resp.setResolvedRequests(resolved);
        resp.setOverdueRequests(overdue);
        resp.setTotalCustomers(customers);
        resp.setTotalSupportAgents(agents);
        resp.setSlaCompliancePercent(slaPercent);

        resp.setRequestsOverTime(buildTimeSeries(all, fromDate, toDate));
        resp.setRequestsByStatus(groupCount(all, sr -> sr.getStatus().name()));
        resp.setRequestsByPriority(groupCount(all, sr -> sr.getPriority().name()));
        resp.setRequestsByCategory(groupCount(all, sr -> sr.getCategory().getName()));
        resp.setAgentPerformance(buildAgentPerformance(all, now));

        resp.setRecentRequests(all.stream()
                .sorted(Comparator.comparing(ServiceRequest::getCreatedAt).reversed())
                .limit(8)
                .map(mapper::toRequestSummary)
                .toList());

        resp.setCriticalAlerts(all.stream()
                .filter(sr -> !RESOLVED_FAMILY.contains(sr.getStatus()))
                .filter(sr -> sr.getPriority() == Priority.CRITICAL || Boolean.TRUE.equals(sr.getEscalated())
                        || (sr.getSlaDeadline() != null && sr.getSlaDeadline().isBefore(now)))
                .sorted(Comparator.comparing(ServiceRequest::getSlaDeadline))
                .limit(6)
                .map(mapper::toRequestSummary)
                .toList());

        return resp;
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardDto.AgentDashboardResponse getAgentDashboard() {
        Long agentId = securityUtils.getCurrentUserId();
        LocalDateTime now = LocalDateTime.now();

        List<ServiceRequest> all = requestRepository.findAll().stream()
                .filter(sr -> sr.getStatus() != RequestStatus.ARCHIVED)
                .toList();

        List<ServiceRequest> mine = all.stream()
                .filter(sr -> sr.getAssignedAgent() != null && sr.getAssignedAgent().getId().equals(agentId))
                .toList();

        List<ServiceRequest> unassigned = all.stream()
                .filter(sr -> sr.getAssignedAgent() == null && !RESOLVED_FAMILY.contains(sr.getStatus()))
                .sorted(Comparator.comparing(ServiceRequest::getSlaDeadline))
                .limit(10)
                .toList();

        long assignedCount = mine.size();
        long pendingCount = mine.stream().filter(sr -> sr.getStatus() == RequestStatus.ASSIGNED || sr.getStatus() == RequestStatus.ON_HOLD).count();
        long inProgressCount = mine.stream().filter(sr -> sr.getStatus() == RequestStatus.IN_PROGRESS).count();
        long resolvedCount = mine.stream().filter(sr -> RESOLVED_FAMILY.contains(sr.getStatus())).count();
        long overdueCount = mine.stream().filter(sr -> !RESOLVED_FAMILY.contains(sr.getStatus())
                && sr.getSlaDeadline() != null && sr.getSlaDeadline().isBefore(now)).count();

        long compliant = mine.stream().filter(sr -> !mapper.isOverdue(sr)).count();
        double slaPercent = assignedCount == 0 ? 100.0 : Math.round((compliant * 1000.0) / assignedCount) / 10.0;

        DashboardDto.AgentDashboardResponse resp = new DashboardDto.AgentDashboardResponse();
        resp.setAssignedRequests(assignedCount);
        resp.setUnassignedWorkload(all.stream()
                .filter(sr -> sr.getAssignedAgent() == null && !RESOLVED_FAMILY.contains(sr.getStatus())).count());
        resp.setPendingRequests(pendingCount);
        resp.setInProgressRequests(inProgressCount);
        resp.setOverdueRequests(overdueCount);
        resp.setResolvedRequests(resolvedCount);
        resp.setSlaCompliancePercent(slaPercent);
        resp.setAssignedTickets(mine.stream()
                .sorted(Comparator.comparing(ServiceRequest::getSlaDeadline))
                .map(mapper::toRequestSummary)
                .toList());
        resp.setUnassignedQueue(unassigned.stream().map(mapper::toRequestSummary).toList());
        return resp;
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardDto.CustomerDashboardResponse getCustomerDashboard() {
        Long customerId = securityUtils.getCurrentUserId();
        List<ServiceRequest> mine = requestRepository.findAll().stream()
                .filter(sr -> sr.getCustomer().getId().equals(customerId))
                .filter(sr -> sr.getStatus() != RequestStatus.ARCHIVED)
                .sorted(Comparator.comparing(ServiceRequest::getCreatedAt).reversed())
                .toList();

        long total = mine.size();
        long pending = mine.stream().filter(sr -> OPEN_FAMILY.contains(sr.getStatus())).count();
        long inProgress = mine.stream().filter(sr -> sr.getStatus() == RequestStatus.IN_PROGRESS).count();
        long resolved = mine.stream().filter(sr -> RESOLVED_FAMILY.contains(sr.getStatus())).count();

        List<ServiceRequestDto.SummaryResponse> pendingFeedback = mine.stream()
                .filter(sr -> RESOLVED_FAMILY.contains(sr.getStatus()))
                .filter(sr -> !feedbackRepository.existsByRequestId(sr.getId()))
                .limit(5)
                .map(mapper::toRequestSummary)
                .toList();

        DashboardDto.CustomerDashboardResponse resp = new DashboardDto.CustomerDashboardResponse();
        resp.setTotalSubmitted(total);
        resp.setPendingRequests(pending);
        resp.setInProgressRequests(inProgress);
        resp.setResolvedRequests(resolved);
        resp.setRecentRequests(mine.stream().limit(10).map(mapper::toRequestSummary).toList());
        resp.setPendingFeedbackRequests(pendingFeedback);
        return resp;
    }

    private List<DashboardDto.TimeSeriesPoint> buildTimeSeries(List<ServiceRequest> all, LocalDate fromDate, LocalDate toDate) {
        LocalDate end = toDate != null ? toDate : LocalDate.now();
        LocalDate start = fromDate != null ? fromDate : end.minusDays(6);
        if (start.isAfter(end)) {
            start = end.minusDays(6);
        }

        Map<LocalDate, long[]> buckets = new LinkedHashMap<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            buckets.put(d, new long[]{0L, 0L});
        }
        for (ServiceRequest sr : all) {
            LocalDate createdDay = sr.getCreatedAt().toLocalDate();
            if (buckets.containsKey(createdDay)) {
                buckets.get(createdDay)[0]++;
            }
            if (sr.getResolvedAt() != null) {
                LocalDate resolvedDay = sr.getResolvedAt().toLocalDate();
                if (buckets.containsKey(resolvedDay)) {
                    buckets.get(resolvedDay)[1]++;
                }
            }
        }
        return buckets.entrySet().stream()
                .map(e -> new DashboardDto.TimeSeriesPoint(e.getKey().format(DAY_FMT), e.getValue()[0], e.getValue()[1]))
                .toList();
    }

    private List<DashboardDto.ChartPoint> groupCount(List<ServiceRequest> list, java.util.function.Function<ServiceRequest, String> keyFn) {
        Map<String, Long> counts = list.stream()
                .collect(Collectors.groupingBy(keyFn, LinkedHashMap::new, Collectors.counting()));
        return counts.entrySet().stream()
                .map(e -> new DashboardDto.ChartPoint(e.getKey(), e.getValue()))
                .toList();
    }

    public List<DashboardDto.AgentPerformancePoint> buildAgentPerformance(List<ServiceRequest> requests, LocalDateTime now) {
        List<User> agents = userRepository.findByRoleAndAccountStatusOrderByFullNameAsc(Role.SUPPORT_AGENT, AccountStatus.ACTIVE);
        List<DashboardDto.AgentPerformancePoint> list = new ArrayList<>();

        for (User agent : agents) {
            List<ServiceRequest> assigned = requests.stream()
                    .filter(sr -> sr.getAssignedAgent() != null && sr.getAssignedAgent().getId().equals(agent.getId()))
                    .toList();

            long total = assigned.size();
            long resolved = assigned.stream().filter(sr -> RESOLVED_FAMILY.contains(sr.getStatus())).count();
            long overdue = assigned.stream().filter(sr -> !RESOLVED_FAMILY.contains(sr.getStatus())
                    && sr.getSlaDeadline() != null && sr.getSlaDeadline().isBefore(now)).count();

            double avgHours = assigned.stream()
                    .filter(sr -> sr.getResolvedAt() != null)
                    .mapToDouble(sr -> Duration.between(sr.getCreatedAt(), sr.getResolvedAt()).toMinutes() / 60.0)
                    .average()
                    .orElse(0.0);

            long compliant = assigned.stream().filter(sr -> !mapper.isOverdue(sr)).count();
            double compliance = total == 0 ? 100.0 : Math.round((compliant * 1000.0) / total) / 10.0;

            DashboardDto.AgentPerformancePoint point = new DashboardDto.AgentPerformancePoint();
            point.setAgentId(agent.getId());
            point.setAgentName(agent.getFullName());
            point.setAssignedCount(total);
            point.setResolvedCount(resolved);
            point.setOverdueCount(overdue);
            point.setAvgResolutionHours(Math.round(avgHours * 10.0) / 10.0);
            point.setSlaCompliancePercent(compliance);
            list.add(point);
        }
        return list;
    }
}
