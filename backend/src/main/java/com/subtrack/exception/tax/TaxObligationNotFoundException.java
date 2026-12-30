package com.subtrack.exception.tax;

public class TaxObligationNotFoundException extends RuntimeException {

    public TaxObligationNotFoundException(String message) {
        super(message);
    }

    public TaxObligationNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
