package com.autoxpress.dto;

import com.autoxpress.entity.MovementType;
import com.autoxpress.entity.StockMovement;

import java.time.LocalDateTime;

public class StockMovementResponse {

    private final Long id;
    private final Long productId;
    private final String productName;
    private final MovementType movementType;
    private final int quantity;
    private final LocalDateTime movementDate;
    private final String referenceType;
    private final Long referenceId;
    private final String description;

    public StockMovementResponse(StockMovement movement) {
        this.id = movement.getId();
        this.productId = movement.getProduct().getId();
        this.productName = movement.getProduct().getName();
        this.movementType = movement.getMovementType();
        this.quantity = movement.getQuantity();
        this.movementDate = movement.getMovementDate();
        this.referenceType = movement.getReferenceType();
        this.referenceId = movement.getReferenceId();
        this.description = movement.getDescription();
    }

    public Long getId() { return id; }
    public Long getProductId() { return productId; }
    public String getProductName() { return productName; }
    public MovementType getMovementType() { return movementType; }
    public int getQuantity() { return quantity; }
    public LocalDateTime getMovementDate() { return movementDate; }
    public String getReferenceType() { return referenceType; }
    public Long getReferenceId() { return referenceId; }
    public String getDescription() { return description; }
}