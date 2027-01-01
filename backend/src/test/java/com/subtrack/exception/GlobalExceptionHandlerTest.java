package com.subtrack.exception;

import com.subtrack.exception.auth.AuthException;
import com.subtrack.exception.exchange.ExchangeRateProviderException;
import com.subtrack.exception.user.LastAdminCannotBeDeletedException;
import com.subtrack.exception.validation.DateRangeInvalidException;
import com.subtrack.exception.category.CategoryNotFoundException;
import com.subtrack.exception.sub.SubscriptionNotFoundException;
import com.subtrack.exception.tax.TaxObligationNotFoundException;
import com.subtrack.exception.user.UserNotFoundException;
import com.subtrack.exception.user.EmailAlreadyTakenException;
import com.subtrack.exception.role.RoleNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler exceptionHandler =
            new GlobalExceptionHandler();

    @Test
    void testHandleUserNotFoundSucceeds() {
        MockHttpServletRequest request = createRequest("/api/test");

        ResponseEntity<ErrorResponse> response =
                exceptionHandler.handleApiException(
                        new UserNotFoundException("User missing"), request);

        assertError(response, HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User missing");
    }

    @Test
    void testHandleSubscriptionNotFoundSucceeds() {
        MockHttpServletRequest request = createRequest("/api/subscriptions/5");

        ResponseEntity<ErrorResponse> response =
                exceptionHandler.handleApiException(
                        new SubscriptionNotFoundException("Subscription missing"),
                        request);

        assertError(
                response,
                HttpStatus.NOT_FOUND,
                "SUBSCRIPTION_NOT_FOUND",
                "Subscription missing");
    }

    @Test
    void testHandleCategoryNotFoundSucceeds() {
        MockHttpServletRequest request = createRequest("/api/categories/5");

        ResponseEntity<ErrorResponse> response =
                exceptionHandler.handleApiException(
                        new CategoryNotFoundException("Category missing"), request);

        assertError(
                response,
                HttpStatus.NOT_FOUND,
                "CATEGORY_NOT_FOUND",
                "Category missing");
    }

    @Test
    void testHandleTaxObligationNotFoundSucceeds() {
        MockHttpServletRequest request = createRequest("/api/taxes/5");

        ResponseEntity<ErrorResponse> response =
                exceptionHandler.handleApiException(
                        new TaxObligationNotFoundException("Tax missing"), request);

        assertError(
                response,
                HttpStatus.NOT_FOUND,
                "TAX_OBLIGATION_NOT_FOUND",
                "Tax missing");
    }

    @Test
    void testHandleAuthExceptionSucceeds() {
        MockHttpServletRequest request = createRequest("/api/auth/login");

        ResponseEntity<ErrorResponse> response =
                exceptionHandler.handleApiException(
                        new AuthException(
                                HttpStatus.BAD_REQUEST,
                                "Invalid credentials"),
                        request);

        assertError(
                response,
                HttpStatus.BAD_REQUEST,
                "BAD_REQUEST",
                "Invalid credentials");
    }

    @Test
    void testHandleConflictExceptionsReturnsConflictCodes() {
        MockHttpServletRequest request = createRequest("/api/admin/users");

        ResponseEntity<ErrorResponse> duplicateEmail = exceptionHandler.handleApiException(
                new EmailAlreadyTakenException("Email is already taken"), request);
        ResponseEntity<ErrorResponse> lastAdmin = exceptionHandler.handleApiException(
                new LastAdminCannotBeDeletedException("The last admin account cannot be deleted"), request);

        assertError(duplicateEmail, HttpStatus.CONFLICT, "EMAIL_ALREADY_TAKEN", "Email is already taken");
        assertError(lastAdmin, HttpStatus.CONFLICT, "LAST_ADMIN_CANNOT_BE_DELETED",
                "The last admin account cannot be deleted");
    }

    @Test
    void testHandleDomainClientAndProviderErrors() {
        MockHttpServletRequest request = createRequest("/api/subscriptions/query");

        assertError(exceptionHandler.handleApiException(
                        new DateRangeInvalidException("Invalid range"), request),
                HttpStatus.BAD_REQUEST, "INVALID_DATE_RANGE", "Invalid range");
        assertError(exceptionHandler.handleApiException(
                        new ExchangeRateProviderException(HttpStatus.BAD_GATEWAY, "Provider returned invalid data"),
                        request),
                HttpStatus.BAD_GATEWAY, "EXCHANGE_RATE_PROVIDER_ERROR", "Provider returned invalid data");
    }

    @Test
    void testHandleMissingRoleAsInternalConfigurationError() {
        MockHttpServletRequest request = createRequest("/api/auth/register");

        ResponseEntity<ErrorResponse> response = exceptionHandler.handleRoleNotFound(
                new RoleNotFoundException("Internal role detail"), request);

        assertError(response, HttpStatus.INTERNAL_SERVER_ERROR, "ROLE_CONFIGURATION_ERROR",
                "A required application role is not configured");
    }

    @Test
    void testHandleAuthenticationExceptionSucceeds() {
        MockHttpServletRequest request = createRequest("/api/auth/login");

        ResponseEntity<ErrorResponse> response =
                exceptionHandler.handleAuthenticationException(
                        new BadCredentialsException("Bad credentials"),
                        request);

        assertError(
                response,
                HttpStatus.UNAUTHORIZED,
                "INVALID_CREDENTIALS",
                "Invalid email or password");
    }

    @Test
    void testHandleAccessDeniedSucceeds() {
        MockHttpServletRequest request = createRequest("/api/subscriptions/query");

        ResponseEntity<ErrorResponse> response =
                exceptionHandler.handleAccessDenied(
                        new AccessDeniedException("Access Denied"), request);

        assertError(
                response,
                HttpStatus.FORBIDDEN,
                "FORBIDDEN",
                "You do not have permission to access this resource");
    }

    @Test
    void testHandleUnexpectedSucceeds() {
        MockHttpServletRequest request = createRequest("/api/test");

        ResponseEntity<ErrorResponse> response =
                exceptionHandler.handleUnexpected(
                        new RuntimeException("Unexpected"),
                        request);

        assertError(
                response,
                HttpStatus.INTERNAL_SERVER_ERROR,
                "INTERNAL_SERVER_ERROR",
                "An unexpected error occurred");
    }

    private MockHttpServletRequest createRequest(String path) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI(path);
        return request;
    }

    private void assertError(
            ResponseEntity<ErrorResponse> response,
            HttpStatus status,
            String code,
            String message) {
        assertEquals(status, response.getStatusCode());
        assertEquals(status.value(), response.getBody().status());
        assertEquals(code, response.getBody().code());
        assertEquals(message, response.getBody().message());
    }
}
