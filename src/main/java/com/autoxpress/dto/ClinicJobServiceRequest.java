package com.autoxpress.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

// One service performed on a job (a line of the clinic bill)
public class ClinicJobServiceRequest {

    @NotNull(message = "Clinic service id is required")
    private Long clinicServiceId;

    @Min(value = 1, message = "Quantity must be at least 1")
    private int quantity = 1;

    // Optional: leave it out to use the catalogue's standard charge
    @Positive(message = "Charge must be greater than zero")
    @Digits(integer = 13, fraction = 2, message = "Charge can have at most 2 decimal places")
    private BigDecimal charge;

    public ClinicJobServiceRequest() { }

    public Long getClinicServiceId() { return clinicServiceId; }
    public void setClinicServiceId(Long clinicServiceId) { this.clinicServiceId = clinicServiceId; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public BigDecimal getCharge() { return charge; }
    public void setCharge(BigDecimal charge) { this.charge = charge; }
}