package com.finpulse.budget.dto;

/**
 * Human-readable spending velocity alert for a single category.
 */
public record VelocityAlert(
        String category,
        String severity,
        String message,
        double spentPercent,
        double elapsedPercent
) {
}
