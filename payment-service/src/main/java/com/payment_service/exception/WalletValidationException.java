package com.payment_service.exception;

public class WalletValidationException extends RuntimeException {
    public WalletValidationException(String message) {
        super(message);
    }
}
