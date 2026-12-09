package com.autoxpress.dto;

import com.autoxpress.entity.MovementType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// A manual stock correction (damaged tyre, stock-take difference, found stock...)
public class StockAdjustmentRequest {

    @NotNull(message = "Product id is required")
    private Long productId;

    // Must be ADJUSTMENT_IN or ADJUSTMENT_OUT. The service rejects any other value.
    @NotNull(message = "Adjustment type is required (ADJUSTMENT_IN or ADJUSTMENT_OUT)")
    private MovementType adjustmentType;

    // Always positive: the type says whether it adds or removes
    @Min(value = 1, message = "Quantity must be at least 1")
    private int quantity;

    // A reason is mandatory, so every correction can be explained later
    @NotBlank(message = "A reason for the adjustment is required")
    @Size(max = 255, message = "Reason must not exceed 255 characters")
    private String description;

    public StockAdjustmentRequest() { }

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }
    public MovementType getAdjustmentType() { return adjustmentType; }
    public void setAdjustmentType(MovementType adjustmentType) { this.adjustmentType = adjustmentType; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}