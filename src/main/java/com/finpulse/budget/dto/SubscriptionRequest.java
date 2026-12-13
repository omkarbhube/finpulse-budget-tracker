package com.finpulse.budget.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Request body for creating a subscription.
 */
public record SubscriptionRequest(
        @NotBlank(message = "name is required")
        String name,

        @NotBlank(message = "category is required")
        String category,

        @NotNull(message = "amount is required")
        @Positive(message = "amount must be greater than zero")
        Double amount,

        @NotBlank(message = "billingCycle is required (MONTHLY or YEARLY)")
        String billingCycle,

        @NotBlank(message = "nextRenewalDate is required (yyyy-MM-dd)")
        String nextRenewalDate,

        Boolean active
) {
}
