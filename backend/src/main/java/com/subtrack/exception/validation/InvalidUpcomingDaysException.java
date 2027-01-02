package com.subtrack.exception.validation;

import com.subtrack.exception.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidUpcomingDaysException extends ApiException {

    public InvalidUpcomingDaysException(String message) {
        super(HttpStatus.BAD_REQUEST, "INVALID_UPCOMING_DAYS", message);
    }
}
