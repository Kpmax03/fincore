package com.payment_service.exception;

public class TrustedServiceRequiredException extends RuntimeException {
    public TrustedServiceRequiredException(String message) {
        super(message);
    }
}
