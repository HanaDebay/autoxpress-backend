package com.autoxpress.service;

import com.autoxpress.dto.ClinicJobRequest;
import com.autoxpress.dto.ClinicJobResponse;
import com.autoxpress.dto.ClinicJobServiceRequest;
import com.autoxpress.entity.ClinicJob;
import com.autoxpress.entity.ClinicJobService;
import com.autoxpress.entity.ClinicJobStatus;
import com.autoxpress.entity.ClinicService;
import com.autoxpress.entity.Customer;
import com.autoxpress.entity.PaymentStatus;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.repository.ClinicJobRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClinicManagementServiceTest {

    @Mock
    private ClinicJobRepository clinicJobRepository;

    @Mock
    private CustomerService customerService;

    @Mock
    private ClinicCatalogueService clinicCatalogueService;

    @Mock
    private ClinicPaymentService clinicPaymentService;

    @InjectMocks
    private ClinicManagementService clinicManagementService;

    @Test
    void createJob_calculatesTotal_usingStandardChargeUnlessOverridden() {
        // Arrange: puncture repair costs 15,000.00 and wheel balancing 12,000.00 in the catalogue
        Customer customer = new Customer();
        customer.setName("Mukasa Auto Garage");
        ClinicService puncture = createCatalogueService("Puncture repair", "15000.00");
        ClinicService balancing = createCatalogueService("Wheel balancing", "12000.00");

        when(customerService.findCustomerOrThrow(1L)).thenReturn(customer);
        when(clinicCatalogueService.findServiceOrThrow(5L)).thenReturn(puncture);
        when(clinicCatalogueService.findServiceOrThrow(6L)).thenReturn(balancing);
        when(clinicJobRepository.countByJobNumberStartingWith(anyString())).thenReturn(0L);
        when(clinicJobRepository.saveAndFlush(any(ClinicJob.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(clinicPaymentService.getAmountPaid(any())).thenReturn(BigDecimal.ZERO);

        ClinicJobRequest request = new ClinicJobRequest();
        request.setCustomerId(1L);
        request.setVehicleRegistration("  uba 123x ");
        request.setTyreDescription("Front left 205/55R16");
        request.setReportedProblem("Slow puncture");
        // 1 puncture repair at the standard charge, and 4 balancings at a negotiated 10,000.00
        request.getServices().add(createLineRequest(5L, 1, null));
        request.getServices().add(createLineRequest(6L, 4, "10000.00"));

        // Act
        ClinicJobResponse response = clinicManagementService.createJob(request);

        // Assert: 15,000.00 + 4 x 10,000.00 = 55,000.00
        assertTrue(response.getJobNumber().startsWith("JOB-"));
        assertTrue(response.getJobNumber().endsWith("-0001"));
        assertEquals("UBA 123X", response.getVehicleRegistration());
        assertEquals(ClinicJobStatus.RECEIVED, response.getStatus());
        assertEquals(2, response.getServices().size());
        assertEquals(0, new BigDecimal("55000.00").compareTo(response.getTotalCharge()));
        assertEquals(0, new BigDecimal("55000.00").compareTo(response.getBalance()));
        assertEquals(PaymentStatus.UNPAID, response.getPaymentStatus());
    }

    @Test
    void changeStatus_toCollected_whenNotFullyPaid_throwsAndSavesNothing() {
        // Arrange: a completed job billed 55,000.00 with only 20,000.00 paid
        ClinicJob job = createJob(ClinicJobStatus.COMPLETED, "55000.00");
        when(clinicJobRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(job));
        when(clinicPaymentService.getAmountPaid(1L)).thenReturn(new BigDecimal("20000.00"));

        // Act + Assert
        assertThrows(BusinessRuleException.class,
                () -> clinicManagementService.changeStatus(1L, ClinicJobStatus.COLLECTED));
        assertEquals(ClinicJobStatus.COMPLETED, job.getStatus());
        verify(clinicJobRepository, never()).saveAndFlush(any(ClinicJob.class));
    }

    @Test
    void changeStatus_toCompleted_whenNoServicesRecorded_throws() {
        ClinicJob job = createJob(ClinicJobStatus.IN_PROGRESS, "0.00");
        when(clinicJobRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(job));

        assertThrows(BusinessRuleException.class,
                () -> clinicManagementService.changeStatus(1L, ClinicJobStatus.COMPLETED));
    }

    @Test
    void changeStatus_toCancelled_whenPaymentsExist_throws() {
        ClinicJob job = createJob(ClinicJobStatus.RECEIVED, "55000.00");
        when(clinicJobRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(job));
        when(clinicPaymentService.getAmountPaid(1L)).thenReturn(new BigDecimal("5000.00"));

        assertThrows(BusinessRuleException.class,
                () -> clinicManagementService.changeStatus(1L, ClinicJobStatus.CANCELLED));
        assertEquals(ClinicJobStatus.RECEIVED, job.getStatus());
    }

    @Test
    void changeStatus_withNotAllowedMove_throws() {
        // COLLECTED is final: it can never go back to RECEIVED
        ClinicJob job = createJob(ClinicJobStatus.COLLECTED, "55000.00");
        when(clinicJobRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(job));

        assertThrows(BusinessRuleException.class,
                () -> clinicManagementService.changeStatus(1L, ClinicJobStatus.RECEIVED));
    }

    @Test
    void addService_toACompletedJob_isRejected() {
        ClinicJob job = createJob(ClinicJobStatus.COMPLETED, "55000.00");
        when(clinicJobRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(job));

        assertThrows(BusinessRuleException.class,
                () -> clinicManagementService.addService(1L, createLineRequest(5L, 1, null)));
        // Nothing was added to the job
        assertEquals(0, job.getServices().size());
    }

    private ClinicJob createJob(ClinicJobStatus status, String totalCharge) {
        ClinicJob job = new ClinicJob();
        job.setStatus(status);
        job.setTotalCharge(new BigDecimal(totalCharge));
        return job;
    }

    private ClinicService createCatalogueService(String name, String standardCharge) {
        ClinicService service = new ClinicService();
        service.setName(name);
        service.setStandardCharge(new BigDecimal(standardCharge));
        return service;
    }

    // A null charge means "use the standard charge"
    private ClinicJobServiceRequest createLineRequest(Long serviceId, int quantity, String charge) {
        ClinicJobServiceRequest line = new ClinicJobServiceRequest();
        line.setClinicServiceId(serviceId);
        line.setQuantity(quantity);
        if (charge != null) {
            line.setCharge(new BigDecimal(charge));
        }
        return line;
    }
}