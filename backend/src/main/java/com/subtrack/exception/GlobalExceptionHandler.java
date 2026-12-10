package com.subtrack.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.Map;
import java.util.TreeMap;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {
        Map<String, String> fieldErrors = new TreeMap<>();

        for (FieldError fieldError : exception.getBindingResult().getFieldErrors()) {
            addError(fieldErrors, fieldError.getField(), fieldError.getDefaultMessage());
        }
        for (ObjectError objectError : exception.getBindingResult().getGlobalErrors()) {
            addError(fieldErrors, "global", objectError.getDefaultMessage());
        }

        return ResponseEntity.status(status).headers(headers).body(ErrorResponse.withFieldErrors(
                HttpStatus.BAD_REQUEST,
                "VALIDATION_FAILED",
                "Request validation failed",
                requestPath(request),
                fieldErrors
        ));
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {
        return ResponseEntity.status(status).headers(headers).body(error(
                status,
                "MALFORMED_REQUEST",
                "Request body is missing or malformed",
                requestPath(request)
        ));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception exception,
            Object body,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {
        return ResponseEntity.status(status).headers(headers).body(error(
                status,
                statusCode(status),
                statusPhrase(status),
                requestPath(request)
        ));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(
            ConstraintViolationException exception,
            HttpServletRequest request
    ) {
        Map<String, String> fieldErrors = new TreeMap<>();
        for (ConstraintViolation<?> violation : exception.getConstraintViolations()) {
            addError(fieldErrors, violation.getPropertyPath().toString(), violation.getMessage());
        }

        return ResponseEntity.badRequest().body(ErrorResponse.withFieldErrors(
                HttpStatus.BAD_REQUEST,
                "VALIDATION_FAILED",
                "Request validation failed",
                request.getRequestURI(),
                fieldErrors
        ));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> handleResponseStatus(
            ResponseStatusException exception,
            HttpServletRequest request
    ) {
        HttpStatusCode status = exception.getStatusCode();
        String message = exception.getReason() == null
                ? statusPhrase(status)
                : exception.getReason();
        return response(status, statusCode(status), message, request.getRequestURI());
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleUserNotFound (
            UserNotFoundException exception,
            HttpServletRequest request
    ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ErrorResponse.of(
           HttpStatus.NOT_FOUND,
           "USER_NOT_FOUND",
           exception.getMessage(),
           request.getRequestURI()
        ));
    }


    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(
            Exception exception,
            HttpServletRequest request
    ) {
        log.error("Unexpected exception while handling request {}", request.getRequestURI(), exception);
        return response(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "INTERNAL_SERVER_ERROR",
                "An unexpected error occurred",
                request.getRequestURI()
        );
    }



    private void addError(Map<String, String> errors, String field, String message) {
        String detail = message == null ? "Invalid value" : message;
        errors.merge(field, detail, (first, next) -> first + "; " + next);
    }

    private ResponseEntity<ErrorResponse> response(
            HttpStatus status,
            String code,
            String message,
            String path
    ) {
        return ResponseEntity.status(status).body(ErrorResponse.of(status, code, message, path));
    }

    private ResponseEntity<ErrorResponse> response(
            HttpStatusCode status,
            String code,
            String message,
            String path
    ) {
        return ResponseEntity.status(status).body(error(status, code, message, path));
    }

    private ErrorResponse error(HttpStatusCode status, String code, String message, String path) {
        return new ErrorResponse(
                status.value(),
                statusPhrase(status),
                code,
                message,
                path,
                java.time.Instant.now(),
                Map.of()
        );
    }

    private String requestPath(WebRequest request) {
        return request instanceof ServletWebRequest servletWebRequest
                ? servletWebRequest.getRequest().getRequestURI()
                : "";
    }

    private String statusCode(HttpStatusCode status) {
        HttpStatus knownStatus = HttpStatus.resolve(status.value());
        return knownStatus == null ? "HTTP_" + status.value() : knownStatus.name();
    }

    private String statusPhrase(HttpStatusCode status) {
        HttpStatus knownStatus = HttpStatus.resolve(status.value());
        return knownStatus == null ? status.toString() : knownStatus.getReasonPhrase();
    }
}
