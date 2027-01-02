package com.subtrack.exception.user;

import com.subtrack.exception.ApiException;
import org.springframework.http.HttpStatus;

public class LastAdminCannotBeDeletedException extends ApiException {

    public LastAdminCannotBeDeletedException(String message) {
        super(HttpStatus.CONFLICT, "LAST_ADMIN_CANNOT_BE_DELETED", message);
    }
}
