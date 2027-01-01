package com.subtrack.exception.user;

import com.subtrack.exception.ApiException;
import org.springframework.http.HttpStatus;

public class EmailAlreadyTakenException extends ApiException {

    public EmailAlreadyTakenException(String message) {
        super(HttpStatus.CONFLICT, "EMAIL_ALREADY_TAKEN", message);
    }

    public EmailAlreadyTakenException(String message, Throwable cause) {
        super(HttpStatus.CONFLICT, "EMAIL_ALREADY_TAKEN", message, cause);
    }
}
