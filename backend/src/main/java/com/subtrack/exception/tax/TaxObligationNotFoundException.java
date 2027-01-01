package com.subtrack.exception.tax;

import com.subtrack.exception.ApiException;
import org.springframework.http.HttpStatus;

public class TaxObligationNotFoundException extends ApiException {

    public TaxObligationNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, "TAX_OBLIGATION_NOT_FOUND", message);
    }

    public TaxObligationNotFoundException(String message, Throwable cause) {
        super(HttpStatus.NOT_FOUND, "TAX_OBLIGATION_NOT_FOUND", message, cause);
    }
}
