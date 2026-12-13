package com.autoxpress.controller;

import com.autoxpress.dto.PaymentRequest;
import com.autoxpress.dto.PaymentResponse;
import com.autoxpress.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

// Payments for product sales. Clinic payments.js live in ClinicPaymentController.
// Payments cannot be edited or deleted: they are financial records.
@RestController
@RequestMapping("/api/payments.js")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    // GET /api/payments.js              all payments.js, newest first
    // GET /api/payments.js?saleId=5     payment history of one sale
    @GetMapping
    public List<PaymentResponse> getPayments(@RequestParam(required = false) Long saleId) {
        if (saleId != null) {
            return paymentService.getPaymentsBySale(saleId);
        }
        return paymentService.getAllPayments();
    }

    // GET /api/payments.js/outstanding-total   total money customers still owe
    // (declared before /{id} so "outstanding-total" is not read as an id)
    @GetMapping("/outstanding-total")
    public BigDecimal getTotalOutstandingCredit() {
        return paymentService.getTotalOutstandingCredit();
    }

    // GET /api/payments.js/12
    @GetMapping("/{id}")
    public PaymentResponse getPayment(@PathVariable Long id) {
        return paymentService.getPaymentById(id);
    }

    // POST /api/payments.js
    // Body: { "saleId": 5, "amountPaid": 200000, "paymentMethod": "CASH", "referenceNumber": "RCPT-001" }
    // Rejected if the amount is more than the sale's outstanding balance.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse recordPayment(@Valid @RequestBody PaymentRequest request) {
        return paymentService.recordPayment(request);
    }
}