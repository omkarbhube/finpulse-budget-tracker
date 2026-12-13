package com.finpulse.budget.dto;

/**
 * Headline key-performance-indicators for the selected month.
 */
public record KpiSummary(
        double totalIncome,
        double totalExpenses,
        double expenseOnly,
        double subscriptionMonthly,
        double remainingBudget,
        double safeDailySpend,
        double savingsRatePercent,
        double expensePercentOfIncome,
        double subscriptionIncomeSharePercent,
        int daysInMonth,
        int daysRemainingInMonth
) {
}
