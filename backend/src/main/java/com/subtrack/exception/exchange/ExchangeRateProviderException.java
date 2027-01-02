package com.subtrack.exception.exchange;

import com.subtrack.exception.ApiException;
import org.springframework.http.HttpStatus;

public class ExchangeRateProviderException extends ApiException {

    public ExchangeRateProviderException(HttpStatus status, String message) {
        super(status, "EXCHANGE_RATE_PROVIDER_ERROR", message);
    }

    public ExchangeRateProviderException(HttpStatus status, String message, Throwable cause) {
        super(status, "EXCHANGE_RATE_PROVIDER_ERROR", message, cause);
    }
}
