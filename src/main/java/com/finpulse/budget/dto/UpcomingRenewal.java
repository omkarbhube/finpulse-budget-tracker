package com.finpulse.budget.dto;

/**
 * A subscription whose renewal falls within the next seven days.
 */
public record UpcomingRenewal(
        Long id,
        String name,
        String category,
        double amount,
        String billingCycle,
        String nextRenewalDate,
        long daysUntil,
        double monthlyCost
) {
}
