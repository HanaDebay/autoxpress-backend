package com.autoxpress.entity;

import java.math.BigDecimal;

// Never stored in the database: always calculated from the sale total and the payments.js.
public enum PaymentStatus {
    UNPAID,
    PARTIALLY_PAID,
    FULLY_PAID;

    // The single place where the status rule lives.
    // compareTo is used because BigDecimal.equals also compares scale (2.50 vs 2.5).
    public static PaymentStatus calculate(BigDecimal totalAmount, BigDecimal amountPaid) {
        if (amountPaid.compareTo(BigDecimal.ZERO) <= 0) {
            return UNPAID;
        }
        if (amountPaid.compareTo(totalAmount) >= 0) {
            return FULLY_PAID;
        }
        return PARTIALLY_PAID;
    }
}