package com.finpulse.budget.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Request body for updating (upserting) a monthly budget together with its category limits.
 */
public record BudgetUpdateRequest(
        @NotBlank(message = "monthYear is required (yyyy-MM)")
        String monthYear,

        @NotNull(message = "monthlyIncome is required")
        @DecimalMin(value = "0.0", message = "monthlyIncome cannot be negative")
        Double monthlyIncome,

        @NotNull(message = "savingsTargetPercent is required")
        @DecimalMin(value = "0.0", message = "savingsTargetPercent cannot be negative")
        @DecimalMax(value = "100.0", message = "savingsTargetPercent cannot exceed 100")
        Double savingsTargetPercent,

        @Valid
        List<CategoryLimitRequest> categoryLimits
) {
}
