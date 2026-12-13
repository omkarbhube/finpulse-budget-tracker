package com.finpulse.budget.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Request body for creating an expense.
 */
public record ExpenseRequest(
        @NotBlank(message = "title is required")
        String title,

        @NotNull(message = "amount is required")
        @Positive(message = "amount must be greater than zero")
        Double amount,

        @NotBlank(message = "category is required")
        String category,

        @NotBlank(message = "expenseDate is required (yyyy-MM-dd)")
        String expenseDate,

        String notes
) {
}
