package com.autoxpress.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Sales made between two dates (both dates included)
public class SalesReportResponse {

    private LocalDate fromDate;
    private LocalDate toDate;
    private int numberOfSales;
    private BigDecimal totalSales;
    // Payments received SO FAR for these sales (not only payments.js made inside the date range)
    private BigDecimal totalPaid;
    private BigDecimal totalOutstanding;
    private int fullyPaidCount;
    private int partiallyPaidCount;
    private int unpaidCount;
    private List<SaleResponse> sales = new ArrayList<>();

    public SalesReportResponse() { }

    public LocalDate getFromDate() { return fromDate; }
    public void setFromDate(LocalDate fromDate) { this.fromDate = fromDate; }
    public LocalDate getToDate() { return toDate; }
    public void setToDate(LocalDate toDate) { this.toDate = toDate; }
    public int getNumberOfSales() { return numberOfSales; }
    public void setNumberOfSales(int numberOfSales) { this.numberOfSales = numberOfSales; }
    public BigDecimal getTotalSales() { return totalSales; }
    public void setTotalSales(BigDecimal totalSales) { this.totalSales = totalSales; }
    public BigDecimal getTotalPaid() { return totalPaid; }
    public void setTotalPaid(BigDecimal totalPaid) { this.totalPaid = totalPaid; }
    public BigDecimal getTotalOutstanding() { return totalOutstanding; }
    public void setTotalOutstanding(BigDecimal totalOutstanding) { this.totalOutstanding = totalOutstanding; }
    public int getFullyPaidCount() { return fullyPaidCount; }
    public void setFullyPaidCount(int fullyPaidCount) { this.fullyPaidCount = fullyPaidCount; }
    public int getPartiallyPaidCount() { return partiallyPaidCount; }
    public void setPartiallyPaidCount(int partiallyPaidCount) { this.partiallyPaidCount = partiallyPaidCount; }
    public int getUnpaidCount() { return unpaidCount; }
    public void setUnpaidCount(int unpaidCount) { this.unpaidCount = unpaidCount; }
    public List<SaleResponse> getSales() { return sales; }
    public void setSales(List<SaleResponse> sales) { this.sales = sales; }
}