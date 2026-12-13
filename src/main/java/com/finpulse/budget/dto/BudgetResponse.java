package com.finpulse.budget.dto;

import java.util.List;

/**
 * Response for {@code GET /api/budget}.
 */
public record BudgetResponse(
        String monthYear,
        double monthlyIncome,
        double savingsTargetPercent,
        double totalAllocated,
        List<CategoryLimitResponse> categoryLimits
) {
}
