package com.autoxpress.dto;

import com.autoxpress.entity.PaymentStatus;
import com.autoxpress.entity.Sale;
import com.autoxpress.entity.SaleItem;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SaleResponse {

    private final Long id;
    private final String invoiceNumber;
    private final Long customerId;
    private final String customerName;
    private final LocalDateTime saleDate;
    private final BigDecimal totalAmount;
    private final BigDecimal amountPaid;
    private final BigDecimal balance;
    private final PaymentStatus paymentStatus;
    private final List<SaleItemResponse> items = new ArrayList<>();

    // amountPaid, balance and paymentStatus are calculated by the service
    // from the payments.js and passed in; they are not columns of the sales table.
    public SaleResponse(Sale sale, BigDecimal amountPaid, BigDecimal balance,
                        PaymentStatus paymentStatus) {
        this.id = sale.getId();
        this.invoiceNumber = sale.getInvoiceNumber();
        this.customerId = sale.getCustomer().getId();
        this.customerName = sale.getCustomer().getName();
        this.saleDate = sale.getSaleDate();
        this.totalAmount = sale.getTotalAmount();
        this.amountPaid = amountPaid;
        this.balance = balance;
        this.paymentStatus = paymentStatus;
        for (SaleItem item : sale.getItems()) {
            this.items.add(new SaleItemResponse(item));
        }
    }

    public Long getId() { return id; }
    public String getInvoiceNumber() { return invoiceNumber; }
    public Long getCustomerId() { return customerId; }
    public String getCustomerName() { return customerName; }
    public LocalDateTime getSaleDate() { return saleDate; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public BigDecimal getAmountPaid() { return amountPaid; }
    public BigDecimal getBalance() { return balance; }
    public PaymentStatus getPaymentStatus() { return paymentStatus; }
    public List<SaleItemResponse> getItems() { return items; }
}