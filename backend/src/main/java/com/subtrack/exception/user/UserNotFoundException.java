package com.subtrack.exception.user;

import com.subtrack.exception.ApiException;
import org.springframework.http.HttpStatus;

public class UserNotFoundException extends ApiException {

    public UserNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", message);
    }

    public UserNotFoundException(String message, Throwable cause) {
        super(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", message, cause);
    }
}
