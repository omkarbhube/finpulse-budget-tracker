package com.finpulse.budget.dto;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Uniform error payload returned by the {@code @RestControllerAdvice}.
 */
public record ApiError(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> details
) {
}
