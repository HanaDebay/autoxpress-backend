package com.autoxpress.exception;

// Thrown when a sale or stock removal would make stock negative.
public class InsufficientStockException extends RuntimeException {

    public InsufficientStockException(String productName, int available, int requested) {
        super("Insufficient stock for '" + productName + "': available "
                + available + ", requested " + requested);
    }
}