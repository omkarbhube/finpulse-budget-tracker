package com.finpulse.budget.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * A single category allocation inside a {@link BudgetUpdateRequest}.
 */
public record CategoryLimitRequest(
        @NotBlank(message = "category is required")
        String category,

        @NotNull(message = "allocatedAmount is required")
        @PositiveOrZero(message = "allocatedAmount cannot be negative")
        Double allocatedAmount
) {
}
