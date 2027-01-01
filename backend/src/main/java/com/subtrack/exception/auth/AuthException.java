package com.subtrack.exception.auth;

import com.subtrack.exception.ApiException;
import org.springframework.http.HttpStatus;

public class AuthException extends ApiException {

    public AuthException(HttpStatus status, String message) {
        super(status, status.name(), message);
    }

    public AuthException(HttpStatus status, String message, Throwable cause) {
        super(status, status.name(), message, cause);
    }

}
