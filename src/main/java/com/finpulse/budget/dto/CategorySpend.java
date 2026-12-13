package com.finpulse.budget.dto;

/**
 * A single slice of the expense-breakdown donut chart.
 */
public record CategorySpend(
        String category,
        double amount,
        double percent
) {
}
