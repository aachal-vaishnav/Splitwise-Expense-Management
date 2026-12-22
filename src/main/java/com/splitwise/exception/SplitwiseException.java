package com.splitwise.exception;

/** Base type for every business-rule violation raised by the application. */
public class SplitwiseException extends RuntimeException {
    public SplitwiseException(String message) {
        super(message);
    }
}
