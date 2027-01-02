package com.subtrack.exception.exchange;

import com.subtrack.exception.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidExchangeRequestException extends ApiException {

    public InvalidExchangeRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, "INVALID_EXCHANGE_REQUEST", message);
    }
}
