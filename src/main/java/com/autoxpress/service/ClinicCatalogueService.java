package com.autoxpress.service;

import com.autoxpress.dto.ClinicServiceRequest;
import com.autoxpress.dto.ClinicServiceResponse;
import com.autoxpress.entity.ClinicService;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.DuplicateResourceException;
import com.autoxpress.exception.ResourceNotFoundException;
import com.autoxpress.repository.ClinicJobServiceRepository;
import com.autoxpress.repository.ClinicServiceRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

// Manages the clinic's price list (the catalogue of services offered)
@Service
@Transactional(readOnly = true)
public class ClinicCatalogueService {

    private final ClinicServiceRepository clinicServiceRepository;
    private final ClinicJobServiceRepository clinicJobServiceRepository;

    public ClinicCatalogueService(ClinicServiceRepository clinicServiceRepository,
                                  ClinicJobServiceRepository clinicJobServiceRepository) {
        this.clinicServiceRepository = clinicServiceRepository;
        this.clinicJobServiceRepository = clinicJobServiceRepository;
    }

    public List<ClinicServiceResponse> getAllServices() {
        return toResponseList(clinicServiceRepository.findAll(Sort.by("name")));
    }

    public ClinicServiceResponse getServiceById(Long id) {
        return new ClinicServiceResponse(findServiceOrThrow(id));
    }

    // An empty keyword returns every service
    public List<ClinicServiceResponse> searchServices(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return getAllServices();
        }
        return toResponseList(clinicServiceRepository.findByNameContainingIgnoreCase(keyword.trim()));
    }

    @Transactional
    public ClinicServiceResponse createService(ClinicServiceRequest request) {
        String name = request.getName().trim();
        if (clinicServiceRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("A clinic service named '" + name + "' already exists");
        }

        ClinicService service = new ClinicService();
        copyRequestToService(request, service);
        return new ClinicServiceResponse(clinicServiceRepository.save(service));
    }

    @Transactional
    public ClinicServiceResponse updateService(Long id, ClinicServiceRequest request) {
        ClinicService service = findServiceOrThrow(id);

        // Only check for duplicates if the name really changed
        String newName = request.getName().trim();
        boolean nameChanged = !service.getName().equalsIgnoreCase(newName);
        if (nameChanged && clinicServiceRepository.existsByNameIgnoreCase(newName)) {
            throw new DuplicateResourceException("A clinic service named '" + newName + "' already exists");
        }

        // Changing the standard charge does not affect old jobs:
        // each job line keeps its own copy of the charge.
        copyRequestToService(request, service);
        return new ClinicServiceResponse(clinicServiceRepository.save(service));
    }

    @Transactional
    public void deleteService(Long id) {
        ClinicService service = findServiceOrThrow(id);

        // Business rule: a service that appears on any job is part of the billing history
        if (clinicJobServiceRepository.existsByClinicServiceId(id)) {
            throw new BusinessRuleException(
                    "Clinic service cannot be deleted because it has been used on clinic jobs");
        }
        clinicServiceRepository.delete(service);
    }

    // Public so ClinicManagementService can reuse it
    public ClinicService findServiceOrThrow(Long id) {
        return clinicServiceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Clinic service", id));
    }

    private void copyRequestToService(ClinicServiceRequest request, ClinicService service) {
        service.setName(request.getName().trim());
        service.setDescription(request.getDescription());
        service.setStandardCharge(request.getStandardCharge());
    }

    private List<ClinicServiceResponse> toResponseList(List<ClinicService> services) {
        List<ClinicServiceResponse> responses = new ArrayList<>();
        for (ClinicService service : services) {
            responses.add(new ClinicServiceResponse(service));
        }
        return responses;
    }
}