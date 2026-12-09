package com.autoxpress.entity;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PaymentStatusTest {

    @Test
    void calculate_withNoPayments_isUnpaid() {
        PaymentStatus status = PaymentStatus.calculate(
                new BigDecimal("100000.00"), BigDecimal.ZERO);

        assertEquals(PaymentStatus.UNPAID, status);
    }

    @Test
    void calculate_withSomeMoneyPaid_isPartiallyPaid() {
        PaymentStatus status = PaymentStatus.calculate(
                new BigDecimal("100000.00"), new BigDecimal("40000.00"));

        assertEquals(PaymentStatus.PARTIALLY_PAID, status);
    }

    @Test
    void calculate_whenPaidEqualsTotal_isFullyPaidEvenWithDifferentScale() {
        // 100000 and 100000.00 are the same amount; compareTo handles that
        PaymentStatus status = PaymentStatus.calculate(
                new BigDecimal("100000.00"), new BigDecimal("100000"));

        assertEquals(PaymentStatus.FULLY_PAID, status);
    }
}