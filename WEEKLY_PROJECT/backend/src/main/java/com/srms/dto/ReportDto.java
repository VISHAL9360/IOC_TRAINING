package com.srms.dto;

import java.util.List;

public class ReportDto {

    public static class MonthlyVolumePoint {
        private String month;
        private long total;
        private long resolved;
        private long overdue;

        public MonthlyVolumePoint() {}
        public MonthlyVolumePoint(String month, long total, long resolved, long overdue) {
            this.month = month;
            this.total = total;
            this.resolved = resolved;
            this.overdue = overdue;
        }

        public String getMonth() { return month; }
        public void setMonth(String month) { this.month = month; }
        public long getTotal() { return total; }
        public void setTotal(long total) { this.total = total; }
        public long getResolved() { return resolved; }
        public void setResolved(long resolved) { this.resolved = resolved; }
        public long getOverdue() { return overdue; }
        public void setOverdue(long overdue) { this.overdue = overdue; }
    }

    public static class RequestsReportResponse {
        private long totalRequests;
        private long openRequests;
        private long resolvedRequests;
        private long closedRequests;
        private double avgResolutionHours;
        private double avgFirstResponseMinutes;
        private double avgCustomerRating;
        private long feedbackCount;
        private List<MonthlyVolumePoint> monthlyVolume;
        private List<DashboardDto.ChartPoint> byCategory;
        private List<DashboardDto.ChartPoint> byPriority;
        private List<DashboardDto.ChartPoint> byStatus;

        public long getTotalRequests() { return totalRequests; }
        public void setTotalRequests(long totalRequests) { this.totalRequests = totalRequests; }
        public long getOpenRequests() { return openRequests; }
        public void setOpenRequests(long openRequests) { this.openRequests = openRequests; }
        public long getResolvedRequests() { return resolvedRequests; }
        public void setResolvedRequests(long resolvedRequests) { this.resolvedRequests = resolvedRequests; }
        public long getClosedRequests() { return closedRequests; }
        public void setClosedRequests(long closedRequests) { this.closedRequests = closedRequests; }
        public double getAvgResolutionHours() { return avgResolutionHours; }
        public void setAvgResolutionHours(double avgResolutionHours) { this.avgResolutionHours = avgResolutionHours; }
        public double getAvgFirstResponseMinutes() { return avgFirstResponseMinutes; }
        public void setAvgFirstResponseMinutes(double avgFirstResponseMinutes) { this.avgFirstResponseMinutes = avgFirstResponseMinutes; }
        public double getAvgCustomerRating() { return avgCustomerRating; }
        public void setAvgCustomerRating(double avgCustomerRating) { this.avgCustomerRating = avgCustomerRating; }
        public long getFeedbackCount() { return feedbackCount; }
        public void setFeedbackCount(long feedbackCount) { this.feedbackCount = feedbackCount; }
        public List<MonthlyVolumePoint> getMonthlyVolume() { return monthlyVolume; }
        public void setMonthlyVolume(List<MonthlyVolumePoint> monthlyVolume) { this.monthlyVolume = monthlyVolume; }
        public List<DashboardDto.ChartPoint> getByCategory() { return byCategory; }
        public void setByCategory(List<DashboardDto.ChartPoint> byCategory) { this.byCategory = byCategory; }
        public List<DashboardDto.ChartPoint> getByPriority() { return byPriority; }
        public void setByPriority(List<DashboardDto.ChartPoint> byPriority) { this.byPriority = byPriority; }
        public List<DashboardDto.ChartPoint> getByStatus() { return byStatus; }
        public void setByStatus(List<DashboardDto.ChartPoint> byStatus) { this.byStatus = byStatus; }
    }

    public static class SlaPriorityBreakdown {
        private String priority;
        private long total;
        private long withinSla;
        private long breached;
        private double compliancePercent;

        public String getPriority() { return priority; }
        public void setPriority(String priority) { this.priority = priority; }
        public long getTotal() { return total; }
        public void setTotal(long total) { this.total = total; }
        public long getWithinSla() { return withinSla; }
        public void setWithinSla(long withinSla) { this.withinSla = withinSla; }
        public long getBreached() { return breached; }
        public void setBreached(long breached) { this.breached = breached; }
        public double getCompliancePercent() { return compliancePercent; }
        public void setCompliancePercent(double compliancePercent) { this.compliancePercent = compliancePercent; }
    }

    public static class SlaReportResponse {
        private long totalEvaluated;
        private long withinSla;
        private long breachedSla;
        private double overallCompliancePercent;
        private double firstResponseCompliancePercent;
        private List<SlaPriorityBreakdown> byPriority;

        public long getTotalEvaluated() { return totalEvaluated; }
        public void setTotalEvaluated(long totalEvaluated) { this.totalEvaluated = totalEvaluated; }
        public long getWithinSla() { return withinSla; }
        public void setWithinSla(long withinSla) { this.withinSla = withinSla; }
        public long getBreachedSla() { return breachedSla; }
        public void setBreachedSla(long breachedSla) { this.breachedSla = breachedSla; }
        public double getOverallCompliancePercent() { return overallCompliancePercent; }
        public void setOverallCompliancePercent(double overallCompliancePercent) { this.overallCompliancePercent = overallCompliancePercent; }
        public double getFirstResponseCompliancePercent() { return firstResponseCompliancePercent; }
        public void setFirstResponseCompliancePercent(double firstResponseCompliancePercent) { this.firstResponseCompliancePercent = firstResponseCompliancePercent; }
        public List<SlaPriorityBreakdown> getByPriority() { return byPriority; }
        public void setByPriority(List<SlaPriorityBreakdown> byPriority) { this.byPriority = byPriority; }
    }

    public static class AgentsReportResponse {
        private List<DashboardDto.AgentPerformancePoint> agents;

        public List<DashboardDto.AgentPerformancePoint> getAgents() { return agents; }
        public void setAgents(List<DashboardDto.AgentPerformancePoint> agents) { this.agents = agents; }
    }
}
