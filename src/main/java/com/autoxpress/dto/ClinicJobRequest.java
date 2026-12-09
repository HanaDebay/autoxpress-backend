package com.autoxpress.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

// Registers a clinic job. Services can be listed now or added later.
// There is no status, jobNumber or totalCharge: the service sets those.
public class ClinicJobRequest {

    @NotNull(message = "Customer id is required")
    private Long customerId;

    // Optional: not every customer knows or brings the vehicle number
    @Size(max = 20, message = "Vehicle registration must not exceed 20 characters")
    private String vehicleRegistration;

    @NotBlank(message = "Tyre description is required")
    @Size(max = 255, message = "Tyre description must not exceed 255 characters")
    private String tyreDescription;

    @NotBlank(message = "Reported problem is required")
    @Size(max = 500, message = "Reported problem must not exceed 500 characters")
    private String reportedProblem;

    @Valid
    private List<ClinicJobServiceRequest> services = new ArrayList<>();

    public ClinicJobRequest() { }

    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
    public String getVehicleRegistration() { return vehicleRegistration; }
    public void setVehicleRegistration(String vehicleRegistration) { this.vehicleRegistration = vehicleRegistration; }
    public String getTyreDescription() { return tyreDescription; }
    public void setTyreDescription(String tyreDescription) { this.tyreDescription = tyreDescription; }
    public String getReportedProblem() { return reportedProblem; }
    public void setReportedProblem(String reportedProblem) { this.reportedProblem = reportedProblem; }
    public List<ClinicJobServiceRequest> getServices() { return services; }
    public void setServices(List<ClinicJobServiceRequest> services) { this.services = services; }
}