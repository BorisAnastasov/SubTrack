package com.subtrack.exception;

import com.subtrack.exception.auth.AuthException;
import com.subtrack.exception.category.CategoryNotFoundException;
import com.subtrack.exception.sub.SubscriptionNotFoundException;
import com.subtrack.exception.tax.TaxObligationNotFoundException;
import com.subtrack.exception.user.UserNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleUserNotFound(
            UserNotFoundException exception,
            HttpServletRequest request
    ) {
        log.error("Unexpected error while handling {}", request.getRequestURI(), exception);
        return notFound("USER_NOT_FOUND", exception, request);
    }

    @ExceptionHandler(SubscriptionNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleSubscriptionNotFound(
            SubscriptionNotFoundException exception,
            HttpServletRequest request
    ) {
        log.error("Unexpected error while handling {}", request.getRequestURI(), exception);
        return notFound("SUBSCRIPTION_NOT_FOUND", exception, request);
    }

    @ExceptionHandler(CategoryNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleCategoryNotFound(
            CategoryNotFoundException exception,
            HttpServletRequest request
    ) {
        return notFound("CATEGORY_NOT_FOUND", exception, request);
    }

    @ExceptionHandler(TaxObligationNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleTaxObligationNotFound(
            TaxObligationNotFoundException exception,
            HttpServletRequest request
    ) {
        return notFound("TAX_OBLIGATION_NOT_FOUND", exception, request);
    }

    @ExceptionHandler(AuthException.class)
    public ResponseEntity<ErrorResponse> handleAuthException(
            AuthException exception,
            HttpServletRequest request
    ) {
        return ResponseEntity.status(exception.getStatus()).body(ErrorResponse.of(
                exception.getStatus(),
                exception.getStatus().name(),
                exception.getMessage(),
                request.getRequestURI()
        ));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthenticationException(
            AuthenticationException exception,
            HttpServletRequest request
    ) {
        HttpStatus status = HttpStatus.UNAUTHORIZED;
        return ResponseEntity.status(status).body(ErrorResponse.of(
                status,
                "INVALID_CREDENTIALS",
                "Invalid email or password",
                request.getRequestURI()
        ));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(
            AccessDeniedException exception,
            HttpServletRequest request
    ) {
        HttpStatus status = HttpStatus.FORBIDDEN;
        return ResponseEntity.status(status).body(ErrorResponse.of(
                status,
                "FORBIDDEN",
                "You do not have permission to access this resource",
                request.getRequestURI()
        ));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(
            Exception exception,
            HttpServletRequest request
    ) {
        log.error("Unexpected error while handling {}", request.getRequestURI(), exception);
        HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
        return ResponseEntity.status(status).body(ErrorResponse.of(
                status,
                "INTERNAL_SERVER_ERROR",
                "An unexpected error occurred",
                request.getRequestURI()
        ));
    }

    private ResponseEntity<ErrorResponse> notFound(
            String code,
            RuntimeException exception,
            HttpServletRequest request
    ) {
        HttpStatus status = HttpStatus.NOT_FOUND;
        return ResponseEntity.status(status).body(ErrorResponse.of(
                status,
                code,
                exception.getMessage(),
                request.getRequestURI()
        ));
    }
}
