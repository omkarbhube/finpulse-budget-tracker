package com.finpulse.budget.dto;

/**
 * Allocated amount for a single category inside a budget response.
 */
public record CategoryLimitResponse(
        String category,
        double allocatedAmount
) {
}
