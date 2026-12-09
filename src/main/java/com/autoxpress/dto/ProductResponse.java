package com.autoxpress.dto;

import com.autoxpress.entity.Product;
import com.autoxpress.entity.ProductCategory;

import java.math.BigDecimal;

public class ProductResponse {

    private final Long id;
    private final String name;
    private final ProductCategory category;
    private final String brand;
    private final String description;
    private final int quantityInStock;
    private final BigDecimal sellingPrice;
    private final int reorderLevel;
    private final boolean lowStock;

    public ProductResponse(Product product) {
        this.id = product.getId();
        this.name = product.getName();
        this.category = product.getCategory();
        this.brand = product.getBrand();
        this.description = product.getDescription();
        this.quantityInStock = product.getQuantityInStock();
        this.sellingPrice = product.getSellingPrice();
        this.reorderLevel = product.getReorderLevel();
        // Same rule as ProductRepository.findLowStockProducts():
        // at or below the reorder level counts as low
        this.lowStock = product.getQuantityInStock() <= product.getReorderLevel();
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public ProductCategory getCategory() { return category; }
    public String getBrand() { return brand; }
    public String getDescription() { return description; }
    public int getQuantityInStock() { return quantityInStock; }
    public BigDecimal getSellingPrice() { return sellingPrice; }
    public int getReorderLevel() { return reorderLevel; }
    public boolean isLowStock() { return lowStock; }
}