package com.autoxpress.entity;

public enum MovementType {
    IMPORT,          // stock received from an import batch
    SALE,            // stock sold to a customer
    ADJUSTMENT_IN,   // manual correction that adds stock
    ADJUSTMENT_OUT   // manual correction that removes stock (damage, loss)
}
