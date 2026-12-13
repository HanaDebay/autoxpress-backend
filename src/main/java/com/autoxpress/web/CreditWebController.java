package com.autoxpress.web;

import com.autoxpress.dto.CreditReportResponse;
import com.autoxpress.dto.SaleResponse;
import com.autoxpress.service.ReportService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

// Read-only: it shows who owes money. Payments are recorded on the Payments page.
@Controller
@RequestMapping("/credit")
public class CreditWebController {

    private final ReportService reportService;

    public CreditWebController(ReportService reportService) {
        this.reportService = reportService;
    }

    // GET /credit   or   /credit?customerId=3   (one customer's statement)
    @GetMapping
    public String showCredit(@RequestParam(required = false) Long customerId, Model model) {
        // The same figures as /api/reports/credit
        CreditReportResponse report = reportService.getCreditReport();

        // The invoices to show: all of them, or only those of the chosen customer
        List<SaleResponse> invoices = new ArrayList<>();
        BigDecimal shownBalance = BigDecimal.ZERO;
        String customerName = null;
        for (SaleResponse sale : report.getOutstandingSales()) {
            // equals, not ==: two Long objects with the same value are not always the same object
            if (customerId == null || customerId.equals(sale.getCustomerId())) {
                invoices.add(sale);
                shownBalance = shownBalance.add(sale.getBalance());
                if (customerId != null) {
                    customerName = sale.getCustomerName();
                }
            }
        }

        model.addAttribute("report", report);
        model.addAttribute("invoices", invoices);
        model.addAttribute("shownBalance", shownBalance);
        model.addAttribute("selectedCustomerId", customerId);
        model.addAttribute("customerName", customerName);
        return "credit"; // templates/credit.html
    }
}