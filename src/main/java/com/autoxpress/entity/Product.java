package com.autoxpress.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "products", indexes = {
        @Index(name = "idx_products_name", columnList = "name"),
        @Index(name = "idx_products_category", columnList = "category")
})
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProductCategory category;

    @Column(length = 100)
    private String brand;

    @Column(length = 500)
    private String description;

    // Changed ONLY by services (import, sale, adjustment), never directly by the API
    @Column(nullable = false)
    private int quantityInStock = 0;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal sellingPrice;

    // When quantityInStock is at or below this number, the product is "low stock"
    @Column(nullable = false)
    private int reorderLevel = 0;

    // Optimistic locking: if two users sell the last tyre at the same moment,
    // the second save fails instead of silently overwriting the first
    @Version
    private Long version;

    public Product() { }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public ProductCategory getCategory() { return category; }
    public void setCategory(ProductCategory category) { this.category = category; }
    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getQuantityInStock() { return quantityInStock; }
    public void setQuantityInStock(int quantityInStock) { this.quantityInStock = quantityInStock; }
    public BigDecimal getSellingPrice() { return sellingPrice; }
    public void setSellingPrice(BigDecimal sellingPrice) { this.sellingPrice = sellingPrice; }
    public int getReorderLevel() { return reorderLevel; }
    public void setReorderLevel(int reorderLevel) { this.reorderLevel = reorderLevel; }
    public Long getVersion() { return version; }
}