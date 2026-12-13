package com.finpulse.budget.dto;

/**
 * API representation of an expense (dates are ISO-8601 strings).
 */
public record ExpenseResponse(
        Long id,
        String title,
        double amount,
        String category,
        String expenseDate,
        String notes
) {
}
