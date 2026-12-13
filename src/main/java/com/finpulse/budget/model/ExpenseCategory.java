package com.finpulse.budget.model;

import com.finpulse.budget.exception.BadRequestException;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Categories an {@link Expense} or a {@link CategoryLimit} can belong to.
 */
public enum ExpenseCategory {
    FOOD,
    RENT,
    TRAVEL,
    SHOPPING,
    ENTERTAINMENT,
    UTILITIES,
    HEALTH,
    OTHER;

    /**
     * Case-insensitive parsing of an expense category supplied by an API client.
     */
    public static ExpenseCategory from(String value) {
        if (value == null) {
            throw new BadRequestException("category is required");
        }
        try {
            return ExpenseCategory.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Unknown expense category '" + value + "'. Allowed values: "
                    + Arrays.stream(values()).map(Enum::name).collect(Collectors.joining(", ")));
        }
    }
}
