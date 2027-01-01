package com.subtrack.exception.sub;

import com.subtrack.exception.ApiException;
import org.springframework.http.HttpStatus;

public class SubscriptionNotFoundException extends ApiException {

    public SubscriptionNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, "SUBSCRIPTION_NOT_FOUND", message);
    }

    public SubscriptionNotFoundException(String message, Throwable cause) {
        super(HttpStatus.NOT_FOUND, "SUBSCRIPTION_NOT_FOUND", message, cause);
    }
}
