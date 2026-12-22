package com.lingotrack.exception;

/** The request is understandable, but a rule of the application forbids it. */
public class BusinessRuleException extends RuntimeException {

    private final BusinessError error;

    public BusinessRuleException(BusinessError error) {
        super(error.message());
        this.error = error;
    }

    public BusinessError error() {
        return error;
    }
}
