package com.autoxpress.dto;

import java.math.BigDecimal;

// One customer's total debt, built up invoice by invoice by ReportService
public class CustomerCreditResponse {

    private final Long customerId;
    private final String customerName;
    private int invoicesWithBalance = 0;
    private BigDecimal outstandingBalance = BigDecimal.ZERO;

    public CustomerCreditResponse(Long customerId, String customerName) {
        this.customerId = customerId;
        this.customerName = customerName;
    }

    // Called once for every unpaid or partly paid invoice of this customer
    public void addInvoice(BigDecimal balance) {
        invoicesWithBalance++;
        outstandingBalance = outstandingBalance.add(balance);
    }

    public Long getCustomerId() { return customerId; }
    public String getCustomerName() { return customerName; }
    public int getInvoicesWithBalance() { return invoicesWithBalance; }
    public BigDecimal getOutstandingBalance() { return outstandingBalance; }
}