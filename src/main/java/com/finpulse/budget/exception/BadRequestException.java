package com.finpulse.budget.exception;

/**
 * Thrown for semantically invalid input that passes bean validation
 * (e.g. an unknown enum value or a malformed date string).
 */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
