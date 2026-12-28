package com.ledger_service.exception;

public class DuplicateLedgerAccountException extends RuntimeException {

    public DuplicateLedgerAccountException(String message) {
        super(message);
    }

    public DuplicateLedgerAccountException(String message, Throwable cause) {
        super(message, cause);
    }
}
