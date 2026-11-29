package com.srms.dto;

import java.util.List;

public class DashboardDto {

    public static class ChartPoint {
        private String name;
        private long value;

        public ChartPoint() {}
        public ChartPoint(String name, long value) {
            this.name = name;
            this.value = value;
        }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public long getValue() { return value; }
        public void setValue(long value) { this.value = value; }
    }

    public static class TimeSeriesPoint {
        private String date;
        private long created;
        private long resolved;

        public TimeSeriesPoint() {}
        public TimeSeriesPoint(String date, long created, long resolved) {
            this.date = date;
            this.created = created;
            this.resolved = resolved;
        }

        public String getDate() { return date; }
        public void setDate(String date) { this.date = date; }
        public long getCreated() { return created; }
        public void setCreated(long created) { this.created = created; }
        public long getResolved() { return resolved; }
        public void setResolved(long resolved) { this.resolved = resolved; }
    }

    public static class AgentPerformancePoint {
        private Long agentId;
        private String agentName;
        private long assignedCount;
        private long resolvedCount;
        private long overdueCount;
        private double avgResolutionHours;
        private double slaCompliancePercent;

        public Long getAgentId() { return agentId; }
        public void setAgentId(Long agentId) { this.agentId = agentId; }
        public String getAgentName() { return agentName; }
        public void setAgentName(String agentName) { this.agentName = agentName; }
        public long getAssignedCount() { return assignedCount; }
        public void setAssignedCount(long assignedCount) { this.assignedCount = assignedCount; }
        public long getResolvedCount() { return resolvedCount; }
        public void setResolvedCount(long resolvedCount) { this.resolvedCount = resolvedCount; }
        public long getOverdueCount() { return overdueCount; }
        public void setOverdueCount(long overdueCount) { this.overdueCount = overdueCount; }
        public double getAvgResolutionHours() { return avgResolutionHours; }
        public void setAvgResolutionHours(double avgResolutionHours) { this.avgResolutionHours = avgResolutionHours; }
        public double getSlaCompliancePercent() { return slaCompliancePercent; }
        public void setSlaCompliancePercent(double slaCompliancePercent) { this.slaCompliancePercent = slaCompliancePercent; }
    }

    public static class AdminDashboardResponse {
        private long totalRequests;
        private long openRequests;
        private long inProgressRequests;
        private long resolvedRequests;
        private long overdueRequests;
        private long totalCustomers;
        private long totalSupportAgents;
        private double slaCompliancePercent;
        private List<TimeSeriesPoint> requestsOverTime;
        private List<ChartPoint> requestsByStatus;
        private List<ChartPoint> requestsByPriority;
        private List<ChartPoint> requestsByCategory;
        private List<AgentPerformancePoint> agentPerformance;
        private List<ServiceRequestDto.SummaryResponse> recentRequests;
        private List<ServiceRequestDto.SummaryResponse> criticalAlerts;

        public long getTotalRequests() { return totalRequests; }
        public void setTotalRequests(long totalRequests) { this.totalRequests = totalRequests; }
        public long getOpenRequests() { return openRequests; }
        public void setOpenRequests(long openRequests) { this.openRequests = openRequests; }
        public long getInProgressRequests() { return inProgressRequests; }
        public void setInProgressRequests(long inProgressRequests) { this.inProgressRequests = inProgressRequests; }
        public long getResolvedRequests() { return resolvedRequests; }
        public void setResolvedRequests(long resolvedRequests) { this.resolvedRequests = resolvedRequests; }
        public long getOverdueRequests() { return overdueRequests; }
        public void setOverdueRequests(long overdueRequests) { this.overdueRequests = overdueRequests; }
        public long getTotalCustomers() { return totalCustomers; }
        public void setTotalCustomers(long totalCustomers) { this.totalCustomers = totalCustomers; }
        public long getTotalSupportAgents() { return totalSupportAgents; }
        public void setTotalSupportAgents(long totalSupportAgents) { this.totalSupportAgents = totalSupportAgents; }
        public double getSlaCompliancePercent() { return slaCompliancePercent; }
        public void setSlaCompliancePercent(double slaCompliancePercent) { this.slaCompliancePercent = slaCompliancePercent; }
        public List<TimeSeriesPoint> getRequestsOverTime() { return requestsOverTime; }
        public void setRequestsOverTime(List<TimeSeriesPoint> requestsOverTime) { this.requestsOverTime = requestsOverTime; }
        public List<ChartPoint> getRequestsByStatus() { return requestsByStatus; }
        public void setRequestsByStatus(List<ChartPoint> requestsByStatus) { this.requestsByStatus = requestsByStatus; }
        public List<ChartPoint> getRequestsByPriority() { return requestsByPriority; }
        public void setRequestsByPriority(List<ChartPoint> requestsByPriority) { this.requestsByPriority = requestsByPriority; }
        public List<ChartPoint> getRequestsByCategory() { return requestsByCategory; }
        public void setRequestsByCategory(List<ChartPoint> requestsByCategory) { this.requestsByCategory = requestsByCategory; }
        public List<AgentPerformancePoint> getAgentPerformance() { return agentPerformance; }
        public void setAgentPerformance(List<AgentPerformancePoint> agentPerformance) { this.agentPerformance = agentPerformance; }
        public List<ServiceRequestDto.SummaryResponse> getRecentRequests() { return recentRequests; }
        public void setRecentRequests(List<ServiceRequestDto.SummaryResponse> recentRequests) { this.recentRequests = recentRequests; }
        public List<ServiceRequestDto.SummaryResponse> getCriticalAlerts() { return criticalAlerts; }
        public void setCriticalAlerts(List<ServiceRequestDto.SummaryResponse> criticalAlerts) { this.criticalAlerts = criticalAlerts; }
    }

    public static class AgentDashboardResponse {
        private long assignedRequests;
        private long unassignedWorkload;
        private long pendingRequests;
        private long inProgressRequests;
        private long overdueRequests;
        private long resolvedRequests;
        private double slaCompliancePercent;
        private List<ServiceRequestDto.SummaryResponse> assignedTickets;
        private List<ServiceRequestDto.SummaryResponse> unassignedQueue;

        public long getAssignedRequests() { return assignedRequests; }
        public void setAssignedRequests(long assignedRequests) { this.assignedRequests = assignedRequests; }
        public long getUnassignedWorkload() { return unassignedWorkload; }
        public void setUnassignedWorkload(long unassignedWorkload) { this.unassignedWorkload = unassignedWorkload; }
        public long getPendingRequests() { return pendingRequests; }
        public void setPendingRequests(long pendingRequests) { this.pendingRequests = pendingRequests; }
        public long getInProgressRequests() { return inProgressRequests; }
        public void setInProgressRequests(long inProgressRequests) { this.inProgressRequests = inProgressRequests; }
        public long getOverdueRequests() { return overdueRequests; }
        public void setOverdueRequests(long overdueRequests) { this.overdueRequests = overdueRequests; }
        public long getResolvedRequests() { return resolvedRequests; }
        public void setResolvedRequests(long resolvedRequests) { this.resolvedRequests = resolvedRequests; }
        public double getSlaCompliancePercent() { return slaCompliancePercent; }
        public void setSlaCompliancePercent(double slaCompliancePercent) { this.slaCompliancePercent = slaCompliancePercent; }
        public List<ServiceRequestDto.SummaryResponse> getAssignedTickets() { return assignedTickets; }
        public void setAssignedTickets(List<ServiceRequestDto.SummaryResponse> assignedTickets) { this.assignedTickets = assignedTickets; }
        public List<ServiceRequestDto.SummaryResponse> getUnassignedQueue() { return unassignedQueue; }
        public void setUnassignedQueue(List<ServiceRequestDto.SummaryResponse> unassignedQueue) { this.unassignedQueue = unassignedQueue; }
    }

    public static class CustomerDashboardResponse {
        private long totalSubmitted;
        private long pendingRequests;
        private long inProgressRequests;
        private long resolvedRequests;
        private List<ServiceRequestDto.SummaryResponse> recentRequests;
        private List<ServiceRequestDto.SummaryResponse> pendingFeedbackRequests;

        public long getTotalSubmitted() { return totalSubmitted; }
        public void setTotalSubmitted(long totalSubmitted) { this.totalSubmitted = totalSubmitted; }
        public long getPendingRequests() { return pendingRequests; }
        public void setPendingRequests(long pendingRequests) { this.pendingRequests = pendingRequests; }
        public long getInProgressRequests() { return inProgressRequests; }
        public void setInProgressRequests(long inProgressRequests) { this.inProgressRequests = inProgressRequests; }
        public long getResolvedRequests() { return resolvedRequests; }
        public void setResolvedRequests(long resolvedRequests) { this.resolvedRequests = resolvedRequests; }
        public List<ServiceRequestDto.SummaryResponse> getRecentRequests() { return recentRequests; }
        public void setRecentRequests(List<ServiceRequestDto.SummaryResponse> recentRequests) { this.recentRequests = recentRequests; }
        public List<ServiceRequestDto.SummaryResponse> getPendingFeedbackRequests() { return pendingFeedbackRequests; }
        public void setPendingFeedbackRequests(List<ServiceRequestDto.SummaryResponse> pendingFeedbackRequests) { this.pendingFeedbackRequests = pendingFeedbackRequests; }
    }
}
