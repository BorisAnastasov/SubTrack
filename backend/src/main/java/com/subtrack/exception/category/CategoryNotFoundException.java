package com.subtrack.exception.category;

import com.subtrack.exception.ApiException;
import org.springframework.http.HttpStatus;

public class CategoryNotFoundException extends ApiException {

    public CategoryNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, "CATEGORY_NOT_FOUND", message);
    }

    public CategoryNotFoundException(String message, Throwable cause) {
        super(HttpStatus.NOT_FOUND, "CATEGORY_NOT_FOUND", message, cause);
    }
}
