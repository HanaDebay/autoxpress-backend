package com.autoxpress.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

// One product line in a sale. There is no price field:
// the price always comes from the product, never from the client.
public class SaleItemRequest {

    @NotNull(message = "Product id is required")
    private Long productId;

    @Min(value = 1, message = "Quantity must be at least 1")
    private int quantity;

    public SaleItemRequest() { }

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
}