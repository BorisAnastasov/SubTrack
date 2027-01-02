package com.subtrack.exception.validation;

import com.subtrack.exception.ApiException;
import org.springframework.http.HttpStatus;

public class DateRangeInvalidException extends ApiException {

    public DateRangeInvalidException(String message) {
        super(HttpStatus.BAD_REQUEST, "INVALID_DATE_RANGE", message);
    }
}
