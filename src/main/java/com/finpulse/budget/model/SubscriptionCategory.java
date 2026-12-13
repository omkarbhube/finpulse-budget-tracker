package com.finpulse.budget.model;

import com.finpulse.budget.exception.BadRequestException;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Categories used to group recurring {@link Subscription} services so that
 * overlapping plans (e.g. two STREAMING services) can be detected.
 */
public enum SubscriptionCategory {
    STREAMING,
    MUSIC,
    CLOUD,
    FITNESS,
    SOFTWARE,
    OTHER;

    /**
     * Case-insensitive parsing of a subscription category supplied by an API client.
     */
    public static SubscriptionCategory from(String value) {
        if (value == null) {
            throw new BadRequestException("category is required");
        }
        try {
            return SubscriptionCategory.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Unknown subscription category '" + value + "'. Allowed values: "
                    + Arrays.stream(values()).map(Enum::name).collect(Collectors.joining(", ")));
        }
    }
}
