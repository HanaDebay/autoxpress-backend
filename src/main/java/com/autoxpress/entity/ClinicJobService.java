package com.autoxpress.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

// A service PERFORMED on a job (links a ClinicJob to a ClinicService)
@Entity
@Table(name = "clinic_job_services")
public class ClinicJobService {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "clinic_job_id", nullable = false)
    private ClinicJob clinicJob;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "clinic_service_id", nullable = false)
    private ClinicService clinicService;

    @Column(nullable = false)
    private int quantity = 1;

    // Price actually charged (copied from the standard charge, but can be negotiated)
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal charge;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal lineTotal;

    public ClinicJobService() { }

    public Long getId() { return id; }
    public ClinicJob getClinicJob() { return clinicJob; }
    public void setClinicJob(ClinicJob clinicJob) { this.clinicJob = clinicJob; }
    public ClinicService getClinicService() { return clinicService; }
    public void setClinicService(ClinicService clinicService) { this.clinicService = clinicService; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public BigDecimal getCharge() { return charge; }
    public void setCharge(BigDecimal charge) { this.charge = charge; }
    public BigDecimal getLineTotal() { return lineTotal; }
    public void setLineTotal(BigDecimal lineTotal) { this.lineTotal = lineTotal; }
}