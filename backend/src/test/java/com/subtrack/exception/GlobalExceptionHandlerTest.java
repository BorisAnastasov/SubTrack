package com.subtrack.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void validationErrorsIncludeFieldDetailsAndRequestPath() {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "request");
        bindingResult.addError(new FieldError("request", "email", "Invalid email format"));
        MethodArgumentNotValidException exception = new MethodArgumentNotValidException(null, bindingResult);
        MockHttpServletRequest servletRequest = new MockHttpServletRequest();
        servletRequest.setRequestURI("/api/auth/register");

        ErrorResponse response = (ErrorResponse) handler.handleMethodArgumentNotValid(
                exception,
                new HttpHeaders(),
                HttpStatus.BAD_REQUEST,
                new ServletWebRequest(servletRequest)
        ).getBody();

        assertEquals(400, response.status());
        assertEquals("VALIDATION_FAILED", response.code());
        assertEquals("Request validation failed", response.message());
        assertEquals("/api/auth/register", response.path());
        assertEquals("Invalid email format", response.fieldErrors().get("email"));
    }

    @Test
    void responseStatusExceptionsKeepTheirStatusAndReason() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/subscriptions/42");

        ErrorResponse response = handler.handleResponseStatus(
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Subscription not found"),
                request
        ).getBody();

        assertEquals(404, response.status());
        assertEquals("NOT_FOUND", response.code());
        assertEquals("Subscription not found", response.message());
        assertEquals("/api/subscriptions/42", response.path());
        assertEquals("Not Found", response.error());
    }
}
