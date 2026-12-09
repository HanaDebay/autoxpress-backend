package com.autoxpress.controller;

import com.autoxpress.dto.ClinicJobRequest;
import com.autoxpress.dto.ClinicJobResponse;
import com.autoxpress.dto.ClinicJobServiceRequest;
import com.autoxpress.dto.ClinicStatusRequest;
import com.autoxpress.entity.ClinicJobStatus;
import com.autoxpress.service.ClinicManagementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/clinic/jobs")
public class ClinicJobController {

    private final ClinicManagementService clinicManagementService;

    public ClinicJobController(ClinicManagementService clinicManagementService) {
        this.clinicManagementService = clinicManagementService;
    }

    // GET /api/clinic/jobs                        job history, newest first
    // GET /api/clinic/jobs?status=IN_PROGRESS     filter by status (used first)
    // GET /api/clinic/jobs?customerId=1           one customer's jobs (used second)
    // GET /api/clinic/jobs?vehicle=UBA            search by number plate
    @GetMapping
    public List<ClinicJobResponse> getJobs(@RequestParam(required = false) ClinicJobStatus status,
                                           @RequestParam(required = false) Long customerId,
                                           @RequestParam(required = false) String vehicle) {
        if (status != null) {
            return clinicManagementService.getJobsByStatus(status);
        }
        if (customerId != null) {
            return clinicManagementService.getJobsByCustomer(customerId);
        }
        return clinicManagementService.searchByVehicle(vehicle);
    }

    // GET /api/clinic/jobs/number/JOB-20261204-0001
    @GetMapping("/number/{jobNumber}")
    public ClinicJobResponse getJobByNumber(@PathVariable String jobNumber) {
        return clinicManagementService.getJobByNumber(jobNumber);
    }

    @GetMapping("/{id}")
    public ClinicJobResponse getJob(@PathVariable Long id) {
        return clinicManagementService.getJobById(id);
    }

    // Registers a job (status RECEIVED). Services can be listed now or added later.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClinicJobResponse createJob(@Valid @RequestBody ClinicJobRequest request) {
        return clinicManagementService.createJob(request);
    }

    // POST /api/clinic/jobs/5/services   record one more service performed on the job
    @PostMapping("/{id}/services")
    @ResponseStatus(HttpStatus.CREATED)
    public ClinicJobResponse addService(@PathVariable Long id,
                                        @Valid @RequestBody ClinicJobServiceRequest request) {
        return clinicManagementService.addService(id, request);
    }

    // DELETE /api/clinic/jobs/5/services/12   remove a service line.
    // Returns the updated job (so it is 200 with a body, not 204).
    @DeleteMapping("/{jobId}/services/{jobServiceId}")
    public ClinicJobResponse removeService(@PathVariable Long jobId,
                                           @PathVariable Long jobServiceId) {
        return clinicManagementService.removeService(jobId, jobServiceId);
    }

    // PUT /api/clinic/jobs/5/status   body: { "status": "IN_PROGRESS" }
    @PutMapping("/{id}/status")
    public ClinicJobResponse changeStatus(@PathVariable Long id,
                                          @Valid @RequestBody ClinicStatusRequest request) {
        return clinicManagementService.changeStatus(id, request.getStatus());
    }
}