package com.autoxpress.exception;

import com.autoxpress.dto.ApiError;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Arrays;
import java.util.List;

// Turns every exception into the right HTTP status and a consistent JSON body.
// By the time these methods run, any @Transactional method has already rolled back.
@RestControllerAdvice(basePackages = "com.autoxpress.controller")
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // ---------- Our own exceptions (their messages are written by us, so they are safe to show) ----------

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(ResourceNotFoundException ex,
                                                   HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<ApiError> handleBusinessRule(BusinessRuleException ex,
                                                       HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    @ExceptionHandler(InsufficientStockException.class)
    public ResponseEntity<ApiError> handleInsufficientStock(InsufficientStockException ex,
                                                            HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, ex.getMessage(), request);
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ApiError> handleDuplicate(DuplicateResourceException ex,
                                                    HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, ex.getMessage(), request);
    }

    // ---------- Validation and bad requests ----------

    // @Valid failed on a request body: list every field that is wrong
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex,
                                                     HttpServletRequest request) {
        ApiError body = new ApiError(HttpStatus.BAD_REQUEST.value(),
                HttpStatus.BAD_REQUEST.getReasonPhrase(),
                "Validation failed",
                request.getRequestURI());

        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            body.addFieldError(fieldError.getField(), fieldError.getDefaultMessage());
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    // The body is missing, is not valid JSON, has a wrong enum/date/number,
    // or contains a field we don't know
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadableJson(HttpMessageNotReadableException ex,
                                                         HttpServletRequest request) {
        String message = "Request body is missing or is not valid JSON";
        Throwable cause = ex.getCause();

        if (cause instanceof UnrecognizedPropertyException unknownField) {
            message = "Unknown field '" + unknownField.getPropertyName() + "'";
        } else if (cause instanceof InvalidFormatException badValue) {
            String field = buildFieldPath(badValue.getPath());
            message = "Invalid value '" + badValue.getValue() + "' for field '" + field + "'";
            // For an enum, tell the client which values are allowed
            if (badValue.getTargetType() != null && badValue.getTargetType().isEnum()) {
                message += ". Allowed values: "
                        + Arrays.toString(badValue.getTargetType().getEnumConstants());
            }
        }
        return build(HttpStatus.BAD_REQUEST, message, request);
    }

    // A URL value has the wrong type, e.g. ?type=WRONG or /api/customers/abc
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
                                                       HttpServletRequest request) {
        String message = "Invalid value '" + ex.getValue() + "' for parameter '" + ex.getName() + "'";
        Class<?> requiredType = ex.getRequiredType();
        if (requiredType != null && requiredType.isEnum()) {
            message += ". Allowed values: " + Arrays.toString(requiredType.getEnumConstants());
        }
        return build(HttpStatus.BAD_REQUEST, message, request);
    }

    // ---------- Database-level conflicts ----------

    // Two users changed the same record at the same time (@Version on Product,
    // or a row-lock timeout on a sale or clinic job)
    @ExceptionHandler(ConcurrencyFailureException.class)
    public ResponseEntity<ApiError> handleConcurrencyFailure(ConcurrencyFailureException ex,
                                                             HttpServletRequest request) {
        return build(HttpStatus.CONFLICT,
                "This record was changed by another user at the same time. "
                        + "Please reload it and try again.", request);
    }

    // A database constraint was hit (duplicate invoice number, record still referenced...).
    // The SQL details go to the log, never to the client.
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleDataIntegrity(DataIntegrityViolationException ex,
                                                        HttpServletRequest request) {
        log.warn("Data integrity violation on {}: {}",
                request.getRequestURI(), ex.getMostSpecificCause().getMessage());
        return build(HttpStatus.CONFLICT,
                "The request conflicts with existing data, for example a duplicate number "
                        + "or a record that is still in use.", request);
    }

    // ---------- Everything else ----------

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleOthers(Exception ex, HttpServletRequest request) {
        // Spring's own web exceptions (405 wrong HTTP method, 415 wrong content type,
        // 404 unknown URL, 400 missing parameter) already carry the right status.
        // Without this check, the catch-all would turn them into 500 errors.
        if (ex instanceof ErrorResponse springError) {
            HttpStatus status = HttpStatus.valueOf(springError.getStatusCode().value());
            return build(status, ex.getMessage(), request);
        }

        // A genuine bug: log everything for the developer, tell the client almost nothing
        log.error("Unexpected error on {}", request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred. Please try again or contact support.", request);
    }

    // ---------- Helpers ----------

    private ResponseEntity<ApiError> build(HttpStatus status, String message,
                                           HttpServletRequest request) {
        ApiError body = new ApiError(status.value(), status.getReasonPhrase(),
                message, request.getRequestURI());
        return ResponseEntity.status(status).body(body);
    }

    // Turns Jackson's path into text like "items[0].productId"
    private String buildFieldPath(List<JsonMappingException.Reference> path) {
        StringBuilder result = new StringBuilder();
        for (JsonMappingException.Reference reference : path) {
            if (reference.getFieldName() != null) {
                if (result.length() > 0) {
                    result.append(".");
                }
                result.append(reference.getFieldName());
            } else {
                result.append("[").append(reference.getIndex()).append("]");
            }
        }
        return result.toString();
    }
}