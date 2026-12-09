package com.autoxpress.dto;

// One validation problem: which field, and what is wrong with it
public class FieldErrorResponse {

    private final String field;
    private final String message;

    public FieldErrorResponse(String field, String message) {
        this.field = field;
        this.message = message;
    }

    public String getField() { return field; }
    public String getMessage() { return message; }
}