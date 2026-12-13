package com.finpulse.budget.service;

import com.finpulse.budget.exception.BadRequestException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;

/**
 * Small parsing helpers shared by the service layer for month / date inputs
 * coming from API clients as plain strings.
 */
public final class Months {

    private Months() {
    }

    /**
     * Parses a {@code yyyy-MM} string into a {@link YearMonth}.
     */
    public static YearMonth parseMonth(String value) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException("month is required (format yyyy-MM)");
        }
        try {
            return YearMonth.parse(value.trim());
        } catch (DateTimeParseException ex) {
            throw new BadRequestException("Invalid month '" + value + "'. Expected format yyyy-MM");
        }
    }

    /**
     * Parses a {@code yyyy-MM-dd} string into a {@link LocalDate}.
     */
    public static LocalDate parseDate(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException(field + " is required (format yyyy-MM-dd)");
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException ex) {
            throw new BadRequestException("Invalid " + field + " '" + value + "'. Expected format yyyy-MM-dd");
        }
    }
}
