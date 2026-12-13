package com.finpulse.budget.model;

import com.finpulse.budget.exception.BadRequestException;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * How often a {@link Subscription} is charged.
 */
public enum BillingCycle {
    MONTHLY,
    YEARLY;

    /**
     * Case-insensitive parsing of a billing cycle supplied by an API client.
     */
    public static BillingCycle from(String value) {
        if (value == null) {
            throw new BadRequestException("billingCycle is required");
        }
        try {
            return BillingCycle.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Unknown billing cycle '" + value + "'. Allowed values: "
                    + Arrays.stream(values()).map(Enum::name).collect(Collectors.joining(", ")));
        }
    }
}
