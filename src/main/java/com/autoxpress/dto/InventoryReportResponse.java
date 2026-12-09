package com.autoxpress.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class InventoryReportResponse {

    private int totalProducts;
    private long totalUnitsInStock;
    private int lowStockCount;
    private int outOfStockCount;
    // Selling price x quantity for every product (NOT cost: see the design notes)
    private BigDecimal stockValueAtSellingPrice;
    // e.g. { "NEW_TYRE": 40, "USED_TYRE": 12, "SPARE_PART": 85 }
    private Map<String, Long> unitsByCategory = new LinkedHashMap<>();
    private List<ProductResponse> lowStockProducts = new ArrayList<>();

    public InventoryReportResponse() { }

    public int getTotalProducts() { return totalProducts; }
    public void setTotalProducts(int totalProducts) { this.totalProducts = totalProducts; }
    public long getTotalUnitsInStock() { return totalUnitsInStock; }
    public void setTotalUnitsInStock(long totalUnitsInStock) { this.totalUnitsInStock = totalUnitsInStock; }
    public int getLowStockCount() { return lowStockCount; }
    public void setLowStockCount(int lowStockCount) { this.lowStockCount = lowStockCount; }
    public int getOutOfStockCount() { return outOfStockCount; }
    public void setOutOfStockCount(int outOfStockCount) { this.outOfStockCount = outOfStockCount; }
    public BigDecimal getStockValueAtSellingPrice() { return stockValueAtSellingPrice; }
    public void setStockValueAtSellingPrice(BigDecimal stockValueAtSellingPrice) { this.stockValueAtSellingPrice = stockValueAtSellingPrice; }
    public Map<String, Long> getUnitsByCategory() { return unitsByCategory; }
    public void setUnitsByCategory(Map<String, Long> unitsByCategory) { this.unitsByCategory = unitsByCategory; }
    public List<ProductResponse> getLowStockProducts() { return lowStockProducts; }
    public void setLowStockProducts(List<ProductResponse> lowStockProducts) { this.lowStockProducts = lowStockProducts; }
}