package com.autoxpress.dto;

import com.autoxpress.entity.PaymentMethod;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class ClinicPaymentRequest {

    @NotNull(message = "Clinic job id is required")
    private Long clinicJobId;

    @NotNull(message = "Amount paid is required")
    @Positive(message = "Amount paid must be greater than zero")
    @Digits(integer = 13, fraction = 2, message = "Amount paid can have at most 2 decimal places")
    private BigDecimal amountPaid;

    @NotNull(message = "Payment method is required (CASH, MOBILE_MONEY or BANK_TRANSFER)")
    private PaymentMethod paymentMethod;

    @Size(max = 50, message = "Reference number must not exceed 50 characters")
    private String referenceNumber;

    public ClinicPaymentRequest() { }

    public Long getClinicJobId() { return clinicJobId; }
    public void setClinicJobId(Long clinicJobId) { this.clinicJobId = clinicJobId; }
    public BigDecimal getAmountPaid() { return amountPaid; }
    public void setAmountPaid(BigDecimal amountPaid) { this.amountPaid = amountPaid; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(PaymentMethod paymentMethod) { this.paymentMethod = paymentMethod; }
    public String getReferenceNumber() { return referenceNumber; }
    public void setReferenceNumber(String referenceNumber) { this.referenceNumber = referenceNumber; }
}