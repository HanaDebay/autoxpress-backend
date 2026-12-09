package com.autoxpress.service;

import com.autoxpress.dto.ClinicPaymentRequest;
import com.autoxpress.dto.ClinicPaymentResponse;
import com.autoxpress.entity.ClinicJob;
import com.autoxpress.entity.ClinicJobStatus;
import com.autoxpress.entity.ClinicPayment;
import com.autoxpress.entity.PaymentMethod;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.repository.ClinicJobRepository;
import com.autoxpress.repository.ClinicPaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClinicPaymentServiceTest {

    @Mock
    private ClinicPaymentRepository clinicPaymentRepository;

    @Mock
    private ClinicJobRepository clinicJobRepository;

    @InjectMocks
    private ClinicPaymentService clinicPaymentService;

    @Test
    void recordPayment_whenJobIsCancelled_isRejected() {
        ClinicJob job = createJob("JOB-20261204-0001", "55000.00", ClinicJobStatus.CANCELLED);
        when(clinicJobRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(job));

        assertThrows(BusinessRuleException.class,
                () -> clinicPaymentService.recordPayment(createRequest("10000.00")));
        verify(clinicPaymentRepository, never()).save(any(ClinicPayment.class));
    }

    @Test
    void recordPayment_whenAmountExceedsBalance_throwsAndSavesNothing() {
        // Arrange: bill of 55,000.00 with 50,000.00 already paid, so 5,000.00 is owed
        ClinicJob job = createJob("JOB-20261204-0001", "55000.00", ClinicJobStatus.IN_PROGRESS);
        when(clinicJobRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(job));
        when(clinicPaymentRepository.sumAmountPaidByClinicJobId(1L))
                .thenReturn(new BigDecimal("50000.00"));

        // Act + Assert: paying 10,000.00 must be rejected
        assertThrows(BusinessRuleException.class,
                () -> clinicPaymentService.recordPayment(createRequest("10000.00")));
        verify(clinicPaymentRepository, never()).save(any(ClinicPayment.class));
    }

    @Test
    void recordPayment_whenAmountEqualsBalance_savesThePayment() {
        ClinicJob job = createJob("JOB-20261204-0001", "55000.00", ClinicJobStatus.IN_PROGRESS);
        when(clinicJobRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(job));
        when(clinicPaymentRepository.sumAmountPaidByClinicJobId(1L))
                .thenReturn(new BigDecimal("50000.00"));
        when(clinicPaymentRepository.save(any(ClinicPayment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ClinicPaymentResponse response = clinicPaymentService.recordPayment(createRequest("5000.00"));

        assertEquals(0, new BigDecimal("5000.00").compareTo(response.getAmountPaid()));
        assertEquals("JOB-20261204-0001", response.getJobNumber());
    }

    @Test
    void getTotalRevenue_whenThereAreNoPayments_returnsZero() {
        // SUM returns null on an empty table; the service must turn that into zero
        when(clinicPaymentRepository.sumAllAmountPaid()).thenReturn(null);

        assertEquals(0, BigDecimal.ZERO.compareTo(clinicPaymentService.getTotalRevenue()));
    }

    private ClinicJob createJob(String jobNumber, String totalCharge, ClinicJobStatus status) {
        ClinicJob job = new ClinicJob();
        job.setJobNumber(jobNumber);
        job.setTotalCharge(new BigDecimal(totalCharge));
        job.setStatus(status);
        return job;
    }

    private ClinicPaymentRequest createRequest(String amount) {
        ClinicPaymentRequest request = new ClinicPaymentRequest();
        request.setClinicJobId(1L);
        request.setAmountPaid(new BigDecimal(amount));
        request.setPaymentMethod(PaymentMethod.CASH);
        return request;
    }
}