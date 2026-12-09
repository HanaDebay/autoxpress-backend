package com.autoxpress.exception;

// Thrown when a request is valid JSON but breaks a business rule, e.g.
// paying more than the balance, or moving a clinic job from COLLECTED back to RECEIVE.
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}