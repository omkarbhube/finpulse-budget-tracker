package com.finpulse.budget.dto;

import java.util.List;

/**
 * A detected subscription leak: duplicated categories or an over-budget subscription load.
 */
public record SubscriptionLeak(
        String type,
        String category,
        String message,
        double monthlyImpact,
        List<String> subscriptions
) {
}
