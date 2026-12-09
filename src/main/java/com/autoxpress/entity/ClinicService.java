package com.autoxpress.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

// The clinic's price list, e.g. "Puncture repair", "Wheel balancing"
@Entity
@Table(name = "clinic_services")
public class ClinicService {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(length = 255)
    private String description;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal standardCharge;

    public ClinicService() { }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getStandardCharge() { return standardCharge; }
    public void setStandardCharge(BigDecimal standardCharge) { this.standardCharge = standardCharge; }
}