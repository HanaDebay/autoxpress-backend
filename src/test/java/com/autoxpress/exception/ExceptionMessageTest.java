package com.autoxpress.exception;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExceptionMessageTest {

    @Test
    void resourceNotFound_buildsMessageFromNameAndId() {
        ResourceNotFoundException exception = new ResourceNotFoundException("Customer", 5L);

        assertEquals("Customer with id 5 was not found", exception.getMessage());
    }

    @Test
    void insufficientStock_showsAvailableAndRequested() {
        InsufficientStockException exception =
                new InsufficientStockException("Michelin 205/55R16", 3, 10);

        assertEquals("Insufficient stock for 'Michelin 205/55R16': available 3, requested 10",
                exception.getMessage());
    }
}