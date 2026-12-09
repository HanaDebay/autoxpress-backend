package com.autoxpress.exception;

// Thrown when something that must be unique already exists
// (for example a clinic service with the same name).
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}