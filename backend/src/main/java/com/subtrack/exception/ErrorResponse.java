package com.subtrack.exception;

import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.Map;

public record ErrorResponse(
        int status,
        String error,
        String code,
        String message,
        String path,
        Instant timestamp,
        Map<String, String> fieldErrors
) {
    public ErrorResponse {
        fieldErrors = fieldErrors == null ? Map.of() : Map.copyOf(fieldErrors);
    }

    public static ErrorResponse of(HttpStatus status, String code, String message, String path) {
        return new ErrorResponse(
                status.value(),
                status.getReasonPhrase(),
                code,
                message,
                path,
                Instant.now(),
                Map.of()
        );
    }

    public static ErrorResponse withFieldErrors(
            HttpStatus status,
            String code,
            String message,
            String path,
            Map<String, String> fieldErrors
    ) {
        return new ErrorResponse(
                status.value(),
                status.getReasonPhrase(),
                code,
                message,
                path,
                Instant.now(),
                fieldErrors
        );
    }
}
