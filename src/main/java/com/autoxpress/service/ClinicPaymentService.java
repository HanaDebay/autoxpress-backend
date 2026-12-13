package com.autoxpress.service;

import com.autoxpress.dto.ClinicPaymentRequest;
import com.autoxpress.dto.ClinicPaymentResponse;
import com.autoxpress.entity.ClinicJob;
import com.autoxpress.entity.ClinicJobStatus;
import com.autoxpress.entity.ClinicPayment;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.ResourceNotFoundException;
import com.autoxpress.repository.ClinicJobRepository;
import com.autoxpress.repository.ClinicPaymentRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

// Clinic payments.js are kept completely separate from product-sale payments.js
@Service
@Transactional(readOnly = true)
public class ClinicPaymentService {

    private final ClinicPaymentRepository clinicPaymentRepository;
    private final ClinicJobRepository clinicJobRepository;

    public ClinicPaymentService(ClinicPaymentRepository clinicPaymentRepository,
                                ClinicJobRepository clinicJobRepository) {
        this.clinicPaymentRepository = clinicPaymentRepository;
        this.clinicJobRepository = clinicJobRepository;
    }

    // All clinic payments.js, newest first
    public List<ClinicPaymentResponse> getAllPayments() {
        List<ClinicPayment> payments = clinicPaymentRepository.findAll(
                Sort.by(Sort.Direction.DESC, "paymentDate"));
        return toResponseList(payments);
    }

    // Payment history of one job
    public List<ClinicPaymentResponse> getPaymentsByJob(Long clinicJobId) {
        if (!clinicJobRepository.existsById(clinicJobId)) {
            throw new ResourceNotFoundException("Clinic job", clinicJobId);
        }
        return toResponseList(
                clinicPaymentRepository.findByClinicJobIdOrderByPaymentDateDesc(clinicJobId));
    }

    // Total paid so far on a job. SUM returns null when there are no payments.js yet,
    // so null becomes zero here, in one place.
    public BigDecimal getAmountPaid(Long clinicJobId) {
        BigDecimal total = clinicPaymentRepository.sumAmountPaidByClinicJobId(clinicJobId);
        if (total == null) {
            return BigDecimal.ZERO;
        }
        return total;
    }

    // Clinic revenue = money the clinic has actually RECEIVED (dashboard figure)
    public BigDecimal getTotalRevenue() {
        BigDecimal total = clinicPaymentRepository.sumAllAmountPaid();
        if (total == null) {
            return BigDecimal.ZERO;
        }
        return total;
    }

    @Transactional
    public ClinicPaymentResponse recordPayment(ClinicPaymentRequest request) {
        // Lock the job row so two simultaneous payments.js cannot both pass the balance check
        ClinicJob job = clinicJobRepository.findByIdForUpdate(request.getClinicJobId())
                .orElseThrow(() -> new ResourceNotFoundException("Clinic job", request.getClinicJobId()));

        if (job.getStatus() == ClinicJobStatus.CANCELLED) {
            throw new BusinessRuleException("Cannot record a payment for a cancelled job");
        }

        BigDecimal alreadyPaid = getAmountPaid(request.getClinicJobId());
        BigDecimal balance = job.getTotalCharge().subtract(alreadyPaid);

        // Business rule: a customer cannot pay more than they owe
        if (request.getAmountPaid().compareTo(balance) > 0) {
            throw new BusinessRuleException("Payment of " + request.getAmountPaid()
                    + " is more than the outstanding balance of " + balance
                    + " on job " + job.getJobNumber());
        }

        ClinicPayment payment = new ClinicPayment();
        payment.setClinicJob(job);
        payment.setAmountPaid(request.getAmountPaid());
        payment.setPaymentMethod(request.getPaymentMethod());
        payment.setReferenceNumber(request.getReferenceNumber());
        return new ClinicPaymentResponse(clinicPaymentRepository.save(payment));
    }

    private List<ClinicPaymentResponse> toResponseList(List<ClinicPayment> payments) {
        List<ClinicPaymentResponse> responses = new ArrayList<>();
        for (ClinicPayment payment : payments) {
            responses.add(new ClinicPaymentResponse(payment));
        }
        return responses;
    }
}