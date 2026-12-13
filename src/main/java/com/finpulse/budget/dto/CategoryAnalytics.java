package com.finpulse.budget.dto;

/**
 * Per-category budget, actual spend and spending-velocity verdict.
 */
public record CategoryAnalytics(
        String category,
        double allocated,
        double spent,
        double remaining,
        double spentPercent,
        double elapsedPercent,
        String velocityStatus
) {
}
