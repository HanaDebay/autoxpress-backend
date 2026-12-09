package com.autoxpress.controller;

import com.autoxpress.dto.SaleRequest;
import com.autoxpress.dto.SaleResponse;
import com.autoxpress.entity.PaymentStatus;
import com.autoxpress.service.SaleService;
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

import java.util.List;

// Sales cannot be edited or deleted (see "Limits" in Stage 5, Part 4)
@RestController
@RequestMapping("/api/sales")
public class SaleController {

    private final SaleService saleService;

    public SaleController(SaleService saleService) {
        this.saleService = saleService;
    }

    // GET /api/sales                               sales history, newest first
    // GET /api/sales?customerId=1                  one customer's sales (used first)
    // GET /api/sales?paymentStatus=PARTIALLY_PAID  UNPAID, PARTIALLY_PAID or FULLY_PAID
    @GetMapping
    public List<SaleResponse> getSales(@RequestParam(required = false) Long customerId,
                                       @RequestParam(required = false) PaymentStatus paymentStatus) {
        if (customerId != null) {
            return saleService.getSalesByCustomer(customerId);
        }
        if (paymentStatus != null) {
            return saleService.getSalesByPaymentStatus(paymentStatus);
        }
        return saleService.getAllSales();
    }

    // GET /api/sales/recent   the 5 most recent sales
    @GetMapping("/recent")
    public List<SaleResponse> getRecentSales() {
        return saleService.getRecentSales();
    }

    // GET /api/sales/outstanding               every sale that still has a balance
    // GET /api/sales/outstanding?customerId=1  one customer's credit statement
    @GetMapping("/outstanding")
    public List<SaleResponse> getOutstandingSales(@RequestParam(required = false) Long customerId) {
        if (customerId != null) {
            return saleService.getSalesWithBalanceByCustomer(customerId);
        }
        return saleService.getSalesWithBalance();
    }

    // GET /api/sales/invoice/INV-20261204-0001
    @GetMapping("/invoice/{invoiceNumber}")
    public SaleResponse getSaleByInvoiceNumber(@PathVariable String invoiceNumber) {
        return saleService.getSaleByInvoiceNumber(invoiceNumber);
    }

    // GET /api/sales/5   the sale with all its items
    @GetMapping("/{id}")
    public SaleResponse getSale(@PathVariable Long id) {
        return saleService.getSaleById(id);
    }

    // Registers the sale, deducts stock and (optionally) records a first payment,
    // all in one transaction
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SaleResponse createSale(@Valid @RequestBody SaleRequest request) {
        return saleService.createSale(request);
    }
}