package com.autoxpress.exception;

// Thrown when a record does not exist.
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    // Convenience: new ResourceNotFoundException("Customer", 5L)
    // gives the message "Customer with id 5 was not found"
    public ResourceNotFoundException(String resourceName, Long id) {
        super(resourceName + " with id " + id + " was not found");
    }
}