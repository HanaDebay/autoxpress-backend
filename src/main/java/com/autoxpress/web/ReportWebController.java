package com.autoxpress.web;

import com.autoxpress.dto.ClinicPaymentResponse;
import com.autoxpress.dto.PaymentResponse;
import com.autoxpress.dto.SaleResponse;
import com.autoxpress.dto.SalesReportResponse;
import com.autoxpress.entity.PaymentMethod;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.service.ClinicPaymentService;
import com.autoxpress.service.InventoryService;
import com.autoxpress.service.PaymentService;
import com.autoxpress.service.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// Read-only report pages. The figures come from the same services as /api/reports.
@Controller
@RequestMapping("/reports")
public class ReportWebController {

    // Locale.ENGLISH keeps the month names in English, whatever the computer's language is
    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter CHART_FORMAT = DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH);

    private final ReportService reportService;
    private final InventoryService inventoryService;
    private final PaymentService paymentService;
    private final ClinicPaymentService clinicPaymentService;

    public ReportWebController(ReportService reportService,
                               InventoryService inventoryService,
                               PaymentService paymentService,
                               ClinicPaymentService clinicPaymentService) {
        this.reportService = reportService;
        this.inventoryService = inventoryService;
        this.paymentService = paymentService;
        this.clinicPaymentService = clinicPaymentService;
    }

    // GET /reports   (the hub: one card for every report)
    @GetMapping
    public String showReports() {
        return "reports"; // templates/reports.html
    }

    // GET /reports/sales   or   /reports/sales?period=TODAY   or   /reports/sales?from=2026-12-01&to=2026-12-12
    @GetMapping("/sales")
    public String showSalesReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String period,
            Model model) {

        LocalDate fromDate = from;
        LocalDate toDate = to;
        String activePeriod = "CUSTOM";

        // The quick buttons only apply when no dates were typed
        if (from == null && to == null) {
            LocalDate today = LocalDate.now();
            if ("TODAY".equals(period)) {
                fromDate = today;
                toDate = today;
                activePeriod = "TODAY";
            } else if ("YESTERDAY".equals(period)) {
                fromDate = today.minusDays(1);
                toDate = fromDate;
                activePeriod = "YESTERDAY";
            } else if ("LAST_MONTH".equals(period)) {
                LocalDate firstOfThisMonth = today.withDayOfMonth(1);
                fromDate = firstOfThisMonth.minusMonths(1);
                toDate = firstOfThisMonth.minusDays(1);
                activePeriod = "LAST_MONTH";
            } else {
                // Default: this month so far (the service fills in the dates when they are null)
                activePeriod = "THIS_MONTH";
            }
        }

        SalesReportResponse report;
        try {
            report = reportService.getSalesReport(fromDate, toDate);
        } catch (BusinessRuleException ex) {
            // e.g. dates in the wrong order, or a period longer than 366 days
            model.addAttribute("errorMessage", ex.getMessage());
            activePeriod = "THIS_MONTH";
            report = reportService.getSalesReport(null, null);
        }

        // Add up the sales day by day (the list is newest first, and the map keeps that order)
        Map<LocalDate, DailySalesLine> days = new LinkedHashMap<>();
        for (SaleResponse sale : report.getSales()) {
            LocalDate day = sale.getSaleDate().toLocalDate();
            DailySalesLine line = days.get(day);
            if (line == null) {
                line = new DailySalesLine(day);
                days.put(day, line);
            }
            line.addSale(sale.getTotalAmount());
        }
        List<DailySalesLine> dailyLines = new ArrayList<>(days.values());

        // The chart reads left to right, so it goes from the oldest day to the newest
        List<String> chartLabels = new ArrayList<>();
        List<Double> chartValues = new ArrayList<>();
        for (int index = dailyLines.size() - 1; index >= 0; index--) {
            DailySalesLine line = dailyLines.get(index);
            chartLabels.add(line.getDate().format(CHART_FORMAT));
            chartValues.add(line.getTotal().doubleValue());
        }

        model.addAttribute("report", report);
        model.addAttribute("dailyLines", dailyLines);
        model.addAttribute("chartLabels", chartLabels);
        model.addAttribute("chartValues", chartValues);
        model.addAttribute("fromDate", report.getFromDate());
        model.addAttribute("toDate", report.getToDate());
        model.addAttribute("periodText",
                report.getFromDate().format(DAY_FORMAT) + " to " + report.getToDate().format(DAY_FORMAT));
        model.addAttribute("activePeriod", activePeriod);
        return "report-sales"; // templates/report-sales.html
    }

    // GET /reports/inventory
    @GetMapping("/inventory")
    public String showInventoryReport(Model model) {
        model.addAttribute("summary", reportService.getInventoryReport());
        model.addAttribute("products", inventoryService.getStockLevels());
        return "report-inventory"; // templates/report-inventory.html
    }

    // GET /reports/payments   or   /reports/payments?from=2026-12-01&to=2026-12-12&method=CASH
    @GetMapping("/payments")
    public String showPaymentsReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) PaymentMethod method,
            Model model) {

        LocalDate[] range = resolveRange(from, to, model);
        // Start included, end excluded: a payment at 23:59 on the last day still counts
        LocalDateTime start = range[0].atStartOfDay();
        LocalDateTime end = range[1].plusDays(1).atStartOfDay();

        // Every method starts at zero, so a method with no payments still appears in the totals
        Map<String, BigDecimal> totalsByMethod = new LinkedHashMap<>();
        for (PaymentMethod paymentMethod : PaymentMethod.values()) {
            totalsByMethod.put(paymentMethod.name(), BigDecimal.ZERO);
        }

        List<PaymentResponse> shownPayments = new ArrayList<>();
        BigDecimal totalReceived = BigDecimal.ZERO;
        for (PaymentResponse payment : paymentService.getAllPayments()) {
            LocalDateTime paidAt = payment.getPaymentDate();
            boolean inRange = !paidAt.isBefore(start) && paidAt.isBefore(end);
            boolean methodMatches = (method == null || payment.getPaymentMethod() == method);
            if (inRange && methodMatches) {
                shownPayments.add(payment);
                totalReceived = totalReceived.add(payment.getAmountPaid());
                String key = payment.getPaymentMethod().name();
                totalsByMethod.put(key, totalsByMethod.get(key).add(payment.getAmountPaid()));
            }
        }

        model.addAttribute("payments", shownPayments);
        model.addAttribute("totalReceived", totalReceived);
        model.addAttribute("totalsByMethod", totalsByMethod);
        model.addAttribute("fromDate", range[0]);
        model.addAttribute("toDate", range[1]);
        model.addAttribute("selectedMethod", method);
        model.addAttribute("paymentMethods", PaymentMethod.values());
        model.addAttribute("periodText", range[0].format(DAY_FORMAT) + " to " + range[1].format(DAY_FORMAT));
        return "report-payments"; // templates/report-payments.html
    }

    // GET /reports/clinic   or   /reports/clinic?from=2026-12-01&to=2026-12-12
    @GetMapping("/clinic")
    public String showClinicReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            Model model) {

        LocalDate[] range = resolveRange(from, to, model);
        LocalDateTime start = range[0].atStartOfDay();
        LocalDateTime end = range[1].plusDays(1).atStartOfDay();

        // Clinic revenue in the period = clinic payments made in the period
        List<ClinicPaymentResponse> shownPayments = new ArrayList<>();
        BigDecimal revenueInPeriod = BigDecimal.ZERO;
        for (ClinicPaymentResponse payment : clinicPaymentService.getAllPayments()) {
            LocalDateTime paidAt = payment.getPaymentDate();
            if (!paidAt.isBefore(start) && paidAt.isBefore(end)) {
                shownPayments.add(payment);
                revenueInPeriod = revenueInPeriod.add(payment.getAmountPaid());
            }
        }

        // Jobs by status, billed and outstanding cover ALL jobs (the same figures as /api/reports/clinic)
        model.addAttribute("report", reportService.getClinicReport());
        model.addAttribute("payments", shownPayments);
        model.addAttribute("revenueInPeriod", revenueInPeriod);
        model.addAttribute("fromDate", range[0]);
        model.addAttribute("toDate", range[1]);
        model.addAttribute("periodText", range[0].format(DAY_FORMAT) + " to " + range[1].format(DAY_FORMAT));
        return "report-clinic"; // templates/report-clinic.html
    }

    // Fills in missing dates (default: this month so far) and refuses a range that ends before it starts
    private LocalDate[] resolveRange(LocalDate from, LocalDate to, Model model) {
        LocalDate today = LocalDate.now();
        LocalDate toDate = (to == null) ? today : to;
        LocalDate fromDate = (from == null) ? toDate.withDayOfMonth(1) : from;

        if (fromDate.isAfter(toDate)) {
            model.addAttribute("errorMessage",
                    "The from date cannot be after the to date. Showing this month instead.");
            toDate = today;
            fromDate = today.withDayOfMonth(1);
        }
        return new LocalDate[]{fromDate, toDate};
    }
}