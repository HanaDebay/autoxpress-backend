package com.autoxpress.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class CreditReportResponse {

    private BigDecimal totalOutstanding;
    private int customersWithBalance;
    private int invoicesWithBalance;
    // One line per customer, the customer with the OLDEST unpaid invoice first
    private List<CustomerCreditResponse> customers = new ArrayList<>();
    // Every invoice that still has a balance, oldest first
    private List<SaleResponse> outstandingSales = new ArrayList<>();

    public CreditReportResponse() { }

    public BigDecimal getTotalOutstanding() { return totalOutstanding; }
    public void setTotalOutstanding(BigDecimal totalOutstanding) { this.totalOutstanding = totalOutstanding; }
    public int getCustomersWithBalance() { return customersWithBalance; }
    public void setCustomersWithBalance(int customersWithBalance) { this.customersWithBalance = customersWithBalance; }
    public int getInvoicesWithBalance() { return invoicesWithBalance; }
    public void setInvoicesWithBalance(int invoicesWithBalance) { this.invoicesWithBalance = invoicesWithBalance; }
    public List<CustomerCreditResponse> getCustomers() { return customers; }
    public void setCustomers(List<CustomerCreditResponse> customers) { this.customers = customers; }
    public List<SaleResponse> getOutstandingSales() { return outstandingSales; }
    public void setOutstandingSales(List<SaleResponse> outstandingSales) { this.outstandingSales = outstandingSales; }
}