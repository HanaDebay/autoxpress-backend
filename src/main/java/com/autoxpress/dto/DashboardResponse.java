package com.autoxpress.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

// Everything the dashboard screen needs, in one response
public class DashboardResponse {

    private BigDecimal salesToday;
    private BigDecimal salesThisMonth;
    private long totalUnitsInStock;
    private int lowStockCount;
    private List<ProductResponse> lowStockProducts = new ArrayList<>();
    private BigDecimal totalOutstandingCredit;
    private long clinicJobCount;
    private BigDecimal clinicRevenue;
    private List<SaleResponse> recentSales = new ArrayList<>();

    public DashboardResponse() { }

    public BigDecimal getSalesToday() { return salesToday; }
    public void setSalesToday(BigDecimal salesToday) { this.salesToday = salesToday; }
    public BigDecimal getSalesThisMonth() { return salesThisMonth; }
    public void setSalesThisMonth(BigDecimal salesThisMonth) { this.salesThisMonth = salesThisMonth; }
    public long getTotalUnitsInStock() { return totalUnitsInStock; }
    public void setTotalUnitsInStock(long totalUnitsInStock) { this.totalUnitsInStock = totalUnitsInStock; }
    public int getLowStockCount() { return lowStockCount; }
    public void setLowStockCount(int lowStockCount) { this.lowStockCount = lowStockCount; }
    public List<ProductResponse> getLowStockProducts() { return lowStockProducts; }
    public void setLowStockProducts(List<ProductResponse> lowStockProducts) { this.lowStockProducts = lowStockProducts; }
    public BigDecimal getTotalOutstandingCredit() { return totalOutstandingCredit; }
    public void setTotalOutstandingCredit(BigDecimal totalOutstandingCredit) { this.totalOutstandingCredit = totalOutstandingCredit; }
    public long getClinicJobCount() { return clinicJobCount; }
    public void setClinicJobCount(long clinicJobCount) { this.clinicJobCount = clinicJobCount; }
    public BigDecimal getClinicRevenue() { return clinicRevenue; }
    public void setClinicRevenue(BigDecimal clinicRevenue) { this.clinicRevenue = clinicRevenue; }
    public List<SaleResponse> getRecentSales() { return recentSales; }
    public void setRecentSales(List<SaleResponse> recentSales) { this.recentSales = recentSales; }
}