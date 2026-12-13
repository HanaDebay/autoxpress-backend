package com.autoxpress.dto;

import com.autoxpress.entity.ProductCategory;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Digits;

import java.math.BigDecimal;

// Data the client sends to register or update a product.
// There is deliberately NO quantity field: stock changes only through
// imports.html, sales and stock adjustments, so every change leaves a StockMovement record.
public class ProductRequest {

    @NotBlank(message = "Product name is required")
    @Size(max = 150, message = "Product name must not exceed 150 characters")
    private String name;

    @NotNull(message = "Category is required (NEW_TYRE, USED_TYRE or SPARE_PART)")
    private ProductCategory category;

    @Size(max = 100, message = "Brand must not exceed 100 characters")
    private String brand;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    private String description;

    @NotNull(message = "Selling price is required")
    @Positive(message = "Selling price must be greater than zero")
    @Digits(integer = 13, fraction = 2, message = "Selling price can have at most 2 decimal places")
    private BigDecimal sellingPrice;

    @Min(value = 0, message = "Reorder level cannot be negative")
    private int reorderLevel;

    public ProductRequest() { }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public ProductCategory getCategory() { return category; }
    public void setCategory(ProductCategory category) { this.category = category; }
    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getSellingPrice() { return sellingPrice; }
    public void setSellingPrice(BigDecimal sellingPrice) { this.sellingPrice = sellingPrice; }
    public int getReorderLevel() { return reorderLevel; }
    public void setReorderLevel(int reorderLevel) { this.reorderLevel = reorderLevel; }
}