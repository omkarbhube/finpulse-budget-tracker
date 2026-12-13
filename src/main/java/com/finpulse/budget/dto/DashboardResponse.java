package com.finpulse.budget.dto;

import java.util.List;

/**
 * Complete computed payload backing the dashboard.
 */
public record DashboardResponse(
        String month,
        KpiSummary kpis,
        int healthScore,
        String healthGrade,
        String healthInsight,
        ScoreBreakdown scoreBreakdown,
        List<CategoryAnalytics> categoryAnalytics,
        List<VelocityAlert> velocityAlerts,
        List<SubscriptionLeak> subscriptionLeaks,
        List<UpcomingRenewal> upcomingRenewals,
        List<CategorySpend> expenseBreakdown
) {
}
