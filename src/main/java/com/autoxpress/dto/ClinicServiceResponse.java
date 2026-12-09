package com.autoxpress.dto;

import com.autoxpress.entity.ClinicService;

import java.math.BigDecimal;

public class ClinicServiceResponse {

    private final Long id;
    private final String name;
    private final String description;
    private final BigDecimal standardCharge;

    public ClinicServiceResponse(ClinicService service) {
        this.id = service.getId();
        this.name = service.getName();
        this.description = service.getDescription();
        this.standardCharge = service.getStandardCharge();
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public BigDecimal getStandardCharge() { return standardCharge; }
}