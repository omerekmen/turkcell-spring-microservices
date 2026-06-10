package com.turkcell.common.exception;

import java.util.Map;

import org.springframework.http.HttpStatus;

/** Thrown by the mediator ValidationBehavior when a request fails bean validation. */
public class RequestValidationException extends ApiException {

    private final transient Map<String, String> fieldErrors;

    public RequestValidationException(Map<String, String> fieldErrors) {
        super(HttpStatus.BAD_REQUEST, "Validation failed");
        this.fieldErrors = fieldErrors;
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}
