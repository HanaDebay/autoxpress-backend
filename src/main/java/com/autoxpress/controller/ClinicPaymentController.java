package com.autoxpress.controller;

import com.autoxpress.dto.ClinicPaymentRequest;
import com.autoxpress.dto.ClinicPaymentResponse;
import com.autoxpress.service.ClinicPaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Clinic payments.js are kept separate from product-sale payments.js
@RestController
@RequestMapping("/api/clinic/payments.js")
public class ClinicPaymentController {

    private final ClinicPaymentService clinicPaymentService;

    public ClinicPaymentController(ClinicPaymentService clinicPaymentService) {
        this.clinicPaymentService = clinicPaymentService;
    }

    // GET /api/clinic/payments.js            all clinic payments.js, newest first
    // GET /api/clinic/payments.js?jobId=1    payment history of one job
    @GetMapping
    public List<ClinicPaymentResponse> getPayments(@RequestParam(required = false) Long jobId) {
        if (jobId != null) {
            return clinicPaymentService.getPaymentsByJob(jobId);
        }
        return clinicPaymentService.getAllPayments();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClinicPaymentResponse recordPayment(@Valid @RequestBody ClinicPaymentRequest request) {
        return clinicPaymentService.recordPayment(request);
    }
}