package com.subtrack.exception.exchange;

import com.subtrack.exception.ApiException;
import org.springframework.http.HttpStatus;

public class ExchangeRateNotFoundException extends ApiException {

    public ExchangeRateNotFoundException(String message) {
        super(HttpStatus.BAD_REQUEST, "EXCHANGE_RATE_NOT_FOUND", message);
    }
}
