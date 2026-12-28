package com.subtrack.exception;

import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.Map;
import java.util.stream.Collectors;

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
        fieldErrors = fieldErrors == null
                ? Map.of()
                : fieldErrors.entrySet().stream()
                .filter(e -> e.getKey() != null && e.getValue() != null)
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    public static ErrorResponse of(HttpStatus status, String code, String message, String path) {
        return new ErrorResponse(
                status.value(),
                status.getReasonPhrase(),
                code,
                message,
                path,
                Instant.now(),
                Map.of());
    }
}