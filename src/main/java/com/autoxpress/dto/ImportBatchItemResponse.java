package com.autoxpress.dto;

import com.autoxpress.entity.ImportBatchItem;

import java.math.BigDecimal;

public class ImportBatchItemResponse {

    private final Long id;
    private final Long productId;
    private final String productName;
    private final int quantity;
    private final BigDecimal unitPurchaseCost;
    private final BigDecimal unitSellingPrice;
    private final BigDecimal lineTotal;

    public ImportBatchItemResponse(ImportBatchItem item) {
        this.id = item.getId();
        this.productId = item.getProduct().getId();
        this.productName = item.getProduct().getName();
        this.quantity = item.getQuantity();
        this.unitPurchaseCost = item.getUnitPurchaseCost();
        this.unitSellingPrice = item.getUnitSellingPrice();
        this.lineTotal = item.getLineTotal();
    }

    public Long getId() { return id; }
    public Long getProductId() { return productId; }
    public String getProductName() { return productName; }
    public int getQuantity() { return quantity; }
    public BigDecimal getUnitPurchaseCost() { return unitPurchaseCost; }
    public BigDecimal getUnitSellingPrice() { return unitSellingPrice; }
    public BigDecimal getLineTotal() { return lineTotal; }
}