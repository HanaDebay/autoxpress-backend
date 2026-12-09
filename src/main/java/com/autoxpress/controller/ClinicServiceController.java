package com.autoxpress.controller;

import com.autoxpress.dto.ClinicServiceRequest;
import com.autoxpress.dto.ClinicServiceResponse;
import com.autoxpress.service.ClinicCatalogueService;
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

// The clinic's price list
@RestController
@RequestMapping("/api/clinic/services")
public class ClinicServiceController {

    private final ClinicCatalogueService clinicCatalogueService;

    public ClinicServiceController(ClinicCatalogueService clinicCatalogueService) {
        this.clinicCatalogueService = clinicCatalogueService;
    }

    // GET /api/clinic/services               all services
    // GET /api/clinic/services?search=punct  search by name
    @GetMapping
    public List<ClinicServiceResponse> getServices(@RequestParam(required = false) String search) {
        return clinicCatalogueService.searchServices(search);
    }

    @GetMapping("/{id}")
    public ClinicServiceResponse getService(@PathVariable Long id) {
        return clinicCatalogueService.getServiceById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClinicServiceResponse createService(@Valid @RequestBody ClinicServiceRequest request) {
        return clinicCatalogueService.createService(request);
    }

    @PutMapping("/{id}")
    public ClinicServiceResponse updateService(@PathVariable Long id,
                                               @Valid @RequestBody ClinicServiceRequest request) {
        return clinicCatalogueService.updateService(id, request);
    }

    // Refused if the service has been used on any job
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteService(@PathVariable Long id) {
        clinicCatalogueService.deleteService(id);
    }
}