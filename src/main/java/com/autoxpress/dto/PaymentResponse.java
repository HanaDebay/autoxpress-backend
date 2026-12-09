package com.autoxpress.dto;

import com.autoxpress.entity.Payment;
import com.autoxpress.entity.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PaymentResponse {

    private final Long id;
    private final Long saleId;
    private final String invoiceNumber;
    private final BigDecimal amountPaid;
    private final PaymentMethod paymentMethod;
    private final LocalDateTime paymentDate;
    private final String referenceNumber;

    public PaymentResponse(Payment payment) {
        this.id = payment.getId();
        this.saleId = payment.getSale().getId();
        this.invoiceNumber = payment.getSale().getInvoiceNumber();
        this.amountPaid = payment.getAmountPaid();
        this.paymentMethod = payment.getPaymentMethod();
        this.paymentDate = payment.getPaymentDate();
        this.referenceNumber = payment.getReferenceNumber();
    }

    public Long getId() { return id; }
    public Long getSaleId() { return saleId; }
    public String getInvoiceNumber() { return invoiceNumber; }
    public BigDecimal getAmountPaid() { return amountPaid; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public LocalDateTime getPaymentDate() { return paymentDate; }
    public String getReferenceNumber() { return referenceNumber; }
}