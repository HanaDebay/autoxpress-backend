package com.autoxpress.dto;

import com.autoxpress.entity.ClinicJobService;

import java.math.BigDecimal;

public class ClinicJobServiceResponse {

    private final Long id;
    private final Long clinicServiceId;
    private final String serviceName;
    private final int quantity;
    private final BigDecimal charge;
    private final BigDecimal lineTotal;

    public ClinicJobServiceResponse(ClinicJobService line) {
        this.id = line.getId();
        this.clinicServiceId = line.getClinicService().getId();
        this.serviceName = line.getClinicService().getName();
        this.quantity = line.getQuantity();
        this.charge = line.getCharge();
        this.lineTotal = line.getLineTotal();
    }

    public Long getId() { return id; }
    public Long getClinicServiceId() { return clinicServiceId; }
    public String getServiceName() { return serviceName; }
    public int getQuantity() { return quantity; }
    public BigDecimal getCharge() { return charge; }
    public BigDecimal getLineTotal() { return lineTotal; }
}