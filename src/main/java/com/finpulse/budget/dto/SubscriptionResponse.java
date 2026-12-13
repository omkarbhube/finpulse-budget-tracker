package com.finpulse.budget.dto;

/**
 * API representation of a subscription (dates are ISO-8601 strings).
 */
public record SubscriptionResponse(
        Long id,
        String name,
        String category,
        double amount,
        String billingCycle,
        String nextRenewalDate,
        boolean active,
        boolean dueSoon,
        long daysUntilRenewal,
        double monthlyCost
) {
}
