package com.autoxpress.dto;

import com.autoxpress.entity.ClinicJobStatus;
import jakarta.validation.constraints.NotNull;

public class ClinicStatusRequest {

    @NotNull(message = "Status is required (RECEIVED, IN_PROGRESS, COMPLETED, COLLECTED or CANCELLED)")
    private ClinicJobStatus status;

    public ClinicStatusRequest() { }

    public ClinicJobStatus getStatus() { return status; }
    public void setStatus(ClinicJobStatus status) { this.status = status; }
}