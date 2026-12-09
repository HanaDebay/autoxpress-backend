package com.autoxpress.dto;

import com.autoxpress.entity.ClinicPayment;
import com.autoxpress.entity.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ClinicPaymentResponse {

    private final Long id;
    private final Long clinicJobId;
    private final String jobNumber;
    private final BigDecimal amountPaid;
    private final PaymentMethod paymentMethod;
    private final LocalDateTime paymentDate;
    private final String referenceNumber;

    public ClinicPaymentResponse(ClinicPayment payment) {
        this.id = payment.getId();
        this.clinicJobId = payment.getClinicJob().getId();
        this.jobNumber = payment.getClinicJob().getJobNumber();
        this.amountPaid = payment.getAmountPaid();
        this.paymentMethod = payment.getPaymentMethod();
        this.paymentDate = payment.getPaymentDate();
        this.referenceNumber = payment.getReferenceNumber();
    }

    public Long getId() { return id; }
    public Long getClinicJobId() { return clinicJobId; }
    public String getJobNumber() { return jobNumber; }
    public BigDecimal getAmountPaid() { return amountPaid; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public LocalDateTime getPaymentDate() { return paymentDate; }
    public String getReferenceNumber() { return referenceNumber; }
}