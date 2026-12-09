package com.autoxpress.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// The ONE JSON shape used for every error the API returns.
// (Named ApiError because Spring already has its own class called ErrorResponse.)
public class ApiError {

    private final LocalDateTime timestamp = LocalDateTime.now();
    private final int status;
    private final String error;
    private final String message;
    private final String path;

    // Only filled for validation errors; left out of the JSON when empty
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private final List<FieldErrorResponse> fieldErrors = new ArrayList<>();

    public ApiError(int status, String error, String message, String path) {
        this.status = status;
        this.error = error;
        this.message = message;
        this.path = path;
    }

    public void addFieldError(String field, String message) {
        fieldErrors.add(new FieldErrorResponse(field, message));
    }

    public LocalDateTime getTimestamp() { return timestamp; }
    public int getStatus() { return status; }
    public String getError() { return error; }
    public String getMessage() { return message; }
    public String getPath() { return path; }
    public List<FieldErrorResponse> getFieldErrors() { return fieldErrors; }
}