package com.autoxpress.web;

import com.autoxpress.dto.PaymentRequest;
import com.autoxpress.dto.PaymentResponse;
import com.autoxpress.dto.SaleResponse;
import com.autoxpress.entity.PaymentMethod;
import com.autoxpress.entity.PaymentStatus;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.ResourceNotFoundException;
import com.autoxpress.service.PaymentService;
import com.autoxpress.service.SaleService;
import jakarta.validation.Valid;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// Payments can be recorded and viewed, but never edited or deleted
@Controller
@RequestMapping("/payments")
public class PaymentWebController {

    private final PaymentService paymentService;
    private final SaleService saleService;

    public PaymentWebController(PaymentService paymentService, SaleService saleService) {
        this.paymentService = paymentService;
        this.saleService = saleService;
    }

    // GET /payments   or   /payments?saleId=8   or   /payments?invoice=1128&method=CASH
    // saleId chooses the invoice in the payment form; invoice and method filter the history
    @GetMapping
    public String showPayments(@RequestParam(required = false) Long saleId,
                               @RequestParam(required = false) String invoice,
                               @RequestParam(required = false) PaymentMethod method,
                               Model model) {

        // One pass over all sales: collect the invoices that still have a balance
        // and count the sales by payment status
        List<SaleResponse> openInvoices = new ArrayList<>();
        int fullyPaidCount = 0;
        int partiallyPaidCount = 0;
        int unpaidCount = 0;
        for (SaleResponse sale : saleService.getAllSales()) {
            if (sale.getPaymentStatus() == PaymentStatus.FULLY_PAID) {
                fullyPaidCount++;
            } else {
                openInvoices.add(sale);
                if (sale.getPaymentStatus() == PaymentStatus.PARTIALLY_PAID) {
                    partiallyPaidCount++;
                } else {
                    unpaidCount++;
                }
            }
        }

        // An invoice chosen through the address (e.g. from the Credit page) must still have a balance
        Long selectedSaleId = saleId;
        if (saleId != null) {
            boolean isOpen = false;
            for (SaleResponse sale : openInvoices) {
                if (saleId.equals(sale.getId())) {
                    isOpen = true;
                }
            }
            if (!isOpen) {
                model.addAttribute("errorMessage",
                        "That invoice has no outstanding balance or does not exist.");
                selectedSaleId = null;
            }
        }

        // Payment history: keep the payments that match the invoice text and the method
        String invoiceText = "";
        if (invoice != null) {
            invoiceText = invoice.trim().toUpperCase();
        }
        List<PaymentResponse> shownPayments = new ArrayList<>();
        BigDecimal totalShown = BigDecimal.ZERO;
        for (PaymentResponse payment : paymentService.getAllPayments()) {
            boolean invoiceMatches = invoiceText.isEmpty()
                    || payment.getInvoiceNumber().toUpperCase().contains(invoiceText);
            boolean methodMatches = (method == null || payment.getPaymentMethod() == method);
            if (invoiceMatches && methodMatches) {
                shownPayments.add(payment);
                totalShown = totalShown.add(payment.getAmountPaid());
            }
        }

        model.addAttribute("openInvoices", openInvoices);
        model.addAttribute("selectedSaleId", selectedSaleId);
        model.addAttribute("fullyPaidCount", fullyPaidCount);
        model.addAttribute("partiallyPaidCount", partiallyPaidCount);
        model.addAttribute("unpaidCount", unpaidCount);
        model.addAttribute("payments", shownPayments);
        model.addAttribute("totalShown", totalShown);
        model.addAttribute("invoice", invoice);
        model.addAttribute("selectedMethod", method);
        model.addAttribute("paymentMethods", PaymentMethod.values());
        return "payments"; // templates/payments.html
    }

    // POST /payments   (the "Record a payment" form)
    @PostMapping
    public String recordPayment(@Valid @ModelAttribute PaymentRequest request,
                                BindingResult bindingResult,
                                RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", FormErrors.toMessage(bindingResult));
            return backToPayments(request.getSaleId());
        }

        try {
            // The service locks the sale, checks the balance and saves the payment
            PaymentResponse saved = paymentService.recordPayment(request);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Payment of UGX " + formatMoney(saved.getAmountPaid())
                            + " was recorded for invoice " + saved.getInvoiceNumber());
            return "redirect:/payments";
        } catch (ResourceNotFoundException | BusinessRuleException ex) {
            // e.g. "Payment of 900000 is more than the outstanding balance of 400000.00 on invoice ..."
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (ConcurrencyFailureException ex) {
            // Someone else was paying the same invoice at the same moment
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Another payment was being recorded for this invoice at the same moment. "
                            + "Nothing was saved, please check the balance and try again.");
        }
        return backToPayments(request.getSaleId());
    }

    // After a failed attempt, return to the form with the same invoice chosen
    private String backToPayments(Long saleId) {
        if (saleId == null) {
            return "redirect:/payments";
        }
        return "redirect:/payments?saleId=" + saleId;
    }

    // 400000.00 becomes "400,000"; 1500.50 stays "1,500.50"
    private String formatMoney(BigDecimal amount) {
        String text = String.format(Locale.US, "%,.2f", amount);
        if (text.endsWith(".00")) {
            text = text.substring(0, text.length() - 3);
        }
        return text;
    }
}