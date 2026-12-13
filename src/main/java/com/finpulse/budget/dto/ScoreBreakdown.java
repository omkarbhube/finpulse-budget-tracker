package com.finpulse.budget.dto;

/**
 * Transparent breakdown of how the Budget Health Score was computed.
 */
public record ScoreBreakdown(
        double savingsDeduction,
        double categoryDeduction,
        double subscriptionDeduction,
        double totalDeduction,
        double actualSavingsPercent,
        double targetSavingsPercent,
        int overspentCount,
        int highVelocityCount,
        int leakCount
) {
}
