package com.autoxpress.service;

import com.autoxpress.dto.ClinicServiceRequest;
import com.autoxpress.entity.ClinicService;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.DuplicateResourceException;
import com.autoxpress.repository.ClinicJobServiceRepository;
import com.autoxpress.repository.ClinicServiceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClinicCatalogueServiceTest {

    @Mock
    private ClinicServiceRepository clinicServiceRepository;

    @Mock
    private ClinicJobServiceRepository clinicJobServiceRepository;

    @InjectMocks
    private ClinicCatalogueService clinicCatalogueService;

    @Test
    void createService_whenNameAlreadyExists_throwsDuplicateAndSavesNothing() {
        // Arrange: "Puncture repair" is already in the price list
        when(clinicServiceRepository.existsByNameIgnoreCase("Puncture repair")).thenReturn(true);

        ClinicServiceRequest request = new ClinicServiceRequest();
        request.setName("  Puncture repair ");
        request.setStandardCharge(new BigDecimal("15000.00"));

        // Act + Assert
        assertThrows(DuplicateResourceException.class,
                () -> clinicCatalogueService.createService(request));
        verify(clinicServiceRepository, never()).save(any(ClinicService.class));
    }

    @Test
    void deleteService_whenUsedOnAJob_throwsAndDoesNotDelete() {
        // Arrange: the service exists and appears on at least one job
        ClinicService service = new ClinicService();
        when(clinicServiceRepository.findById(1L)).thenReturn(Optional.of(service));
        when(clinicJobServiceRepository.existsByClinicServiceId(1L)).thenReturn(true);

        // Act + Assert
        assertThrows(BusinessRuleException.class,
                () -> clinicCatalogueService.deleteService(1L));
        verify(clinicServiceRepository, never()).delete(any(ClinicService.class));
    }
}