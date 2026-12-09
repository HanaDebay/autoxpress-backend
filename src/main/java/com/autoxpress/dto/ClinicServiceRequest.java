package com.autoxpress.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

// A service in the clinic's price list
public class ClinicServiceRequest {

    @NotBlank(message = "Service name is required")
    @Size(max = 100, message = "Service name must not exceed 100 characters")
    private String name;

    @Size(max = 255, message = "Description must not exceed 255 characters")
    private String description;

    @NotNull(message = "Standard charge is required")
    @Positive(message = "Standard charge must be greater than zero")
    @Digits(integer = 13, fraction = 2, message = "Standard charge can have at most 2 decimal places")
    private BigDecimal standardCharge;

    public ClinicServiceRequest() { }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getStandardCharge() { return standardCharge; }
    public void setStandardCharge(BigDecimal standardCharge) { this.standardCharge = standardCharge; }
}