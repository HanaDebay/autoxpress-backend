package com.autoxpress.service;

import com.autoxpress.dto.PaymentRequest;
import com.autoxpress.dto.PaymentResponse;
import com.autoxpress.entity.Payment;
import com.autoxpress.entity.PaymentMethod;
import com.autoxpress.entity.Sale;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.ResourceNotFoundException;
import com.autoxpress.repository.PaymentRepository;
import com.autoxpress.repository.SaleRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final SaleRepository saleRepository;

    public PaymentService(PaymentRepository paymentRepository, SaleRepository saleRepository) {
        this.paymentRepository = paymentRepository;
        this.saleRepository = saleRepository;
    }

    // ---------- Payment history ----------

    // All payments.js, newest first
    public List<PaymentResponse> getAllPayments() {
        List<Payment> payments = paymentRepository.findAll(Sort.by(Sort.Direction.DESC, "paymentDate"));
        return toResponseList(payments);
    }

    public PaymentResponse getPaymentById(Long id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", id));
        return new PaymentResponse(payment);
    }

    // Payment history of one sale
    public List<PaymentResponse> getPaymentsBySale(Long saleId) {
        if (!saleRepository.existsById(saleId)) {
            throw new ResourceNotFoundException("Sale", saleId);
        }
        List<Payment> payments = paymentRepository.findBySaleIdOrderByPaymentDateDesc(saleId);
        return toResponseList(payments);
    }

    // ---------- Calculations ----------

    // Total paid so far on a sale. SUM returns null when there are no payments.js yet,
    // so we turn null into zero here, in one place.
    public BigDecimal getAmountPaid(Long saleId) {
        BigDecimal total = paymentRepository.sumAmountPaidBySaleId(saleId);
        if (total == null) {
            return BigDecimal.ZERO;
        }
        return total;
    }

    // Money customers still owe across ALL sales (used by the dashboard)
    public BigDecimal getTotalOutstandingCredit() {
        BigDecimal totalSales = saleRepository.sumAllTotalAmount();
        BigDecimal totalPaid = paymentRepository.sumAllAmountPaid();
        if (totalSales == null) {
            totalSales = BigDecimal.ZERO;
        }
        if (totalPaid == null) {
            totalPaid = BigDecimal.ZERO;
        }
        return totalSales.subtract(totalPaid);
    }

    // ---------- Recording payments.js ----------

    // Payment against an existing sale (called by the controller)
    @Transactional
    public PaymentResponse recordPayment(PaymentRequest request) {
        // Lock the sale row so two simultaneous payments.js cannot both pass the balance check
        Sale sale = saleRepository.findByIdForUpdate(request.getSaleId())
                .orElseThrow(() -> new ResourceNotFoundException("Sale", request.getSaleId()));

        Payment payment = addPayment(sale, request.getAmountPaid(),
                request.getPaymentMethod(), request.getReferenceNumber());
        return new PaymentResponse(payment);
    }

    // The one place where a payment is validated and saved.
    // Also used by SaleService for money received at the time of sale.
    @Transactional
    public Payment addPayment(Sale sale, BigDecimal amount, PaymentMethod method,
                              String referenceNumber) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Payment amount must be greater than zero");
        }

        BigDecimal alreadyPaid = getAmountPaid(sale.getId());
        BigDecimal balance = sale.getTotalAmount().subtract(alreadyPaid);

        // Business rule: a customer cannot pay more than they owe
        if (amount.compareTo(balance) > 0) {
            throw new BusinessRuleException("Payment of " + amount
                    + " is more than the outstanding balance of " + balance
                    + " on invoice " + sale.getInvoiceNumber());
        }

        Payment payment = new Payment();
        payment.setSale(sale);
        payment.setAmountPaid(amount);
        payment.setPaymentMethod(method);
        payment.setReferenceNumber(referenceNumber);
        return paymentRepository.save(payment);
    }

    private List<PaymentResponse> toResponseList(List<Payment> payments) {
        List<PaymentResponse> responses = new ArrayList<>();
        for (Payment payment : payments) {
            responses.add(new PaymentResponse(payment));
        }
        return responses;
    }
}