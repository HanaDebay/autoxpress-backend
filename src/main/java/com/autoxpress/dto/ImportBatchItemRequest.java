package com.autoxpress.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

// One product line inside an import request
public class ImportBatchItemRequest {

    @NotNull(message = "Product id is required")
    private Long productId;

    @Min(value = 1, message = "Quantity must be at least 1")
    private int quantity;

    // @Digits stops values like 1.239 that the database (2 decimals) would silently round
    @NotNull(message = "Unit purchase cost is required")
    @Positive(message = "Unit purchase cost must be greater than zero")
    @Digits(integer = 13, fraction = 2, message = "Unit purchase cost can have at most 2 decimal places")
    private BigDecimal unitPurchaseCost;

    // Optional: the selling price planned for this batch
    @Positive(message = "Unit selling price must be greater than zero")
    @Digits(integer = 13, fraction = 2, message = "Unit selling price can have at most 2 decimal places")
    private BigDecimal unitSellingPrice;

    public ImportBatchItemRequest() { }

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public BigDecimal getUnitPurchaseCost() { return unitPurchaseCost; }
    public void setUnitPurchaseCost(BigDecimal unitPurchaseCost) { this.unitPurchaseCost = unitPurchaseCost; }
    public BigDecimal getUnitSellingPrice() { return unitSellingPrice; }
    public void setUnitSellingPrice(BigDecimal unitSellingPrice) { this.unitSellingPrice = unitSellingPrice; }
}