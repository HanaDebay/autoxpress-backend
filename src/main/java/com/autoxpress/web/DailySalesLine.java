package com.autoxpress.web;

import java.math.BigDecimal;
import java.time.LocalDate;

// One row of the "sales per day" table: how many sales there were on a day and their total
public class DailySalesLine {

    private final LocalDate date;
    private int numberOfSales = 0;
    private BigDecimal total = BigDecimal.ZERO;

    public DailySalesLine(LocalDate date) {
        this.date = date;
    }

    // Called once for every sale made on this day
    public void addSale(BigDecimal amount) {
        numberOfSales++;
        total = total.add(amount);
    }

    public LocalDate getDate() { return date; }
    public int getNumberOfSales() { return numberOfSales; }
    public BigDecimal getTotal() { return total; }
}