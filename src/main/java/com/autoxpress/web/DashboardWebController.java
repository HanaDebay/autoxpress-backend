package com.autoxpress.web;

import com.autoxpress.dto.DashboardResponse;
import com.autoxpress.dto.SaleResponse;
import com.autoxpress.dto.SalesReportResponse;
import com.autoxpress.service.ReportService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// A PAGE controller: it returns the NAME of a template, not JSON.
@Controller
public class DashboardWebController {

    // The chart shows today and the 6 days before it
    private static final int CHART_DAYS = 7;
    private static final DateTimeFormatter CHART_FORMAT =
            DateTimeFormatter.ofPattern("EEE dd MMM", Locale.ENGLISH);

    private final ReportService reportService;

    public DashboardWebController(ReportService reportService) {
        this.reportService = reportService;
    }

    // Opens http://localhost:8080/
    @GetMapping("/dashboard")
    public String showDashboard(Model model) {
        // The same figures that /api/reports/dashboard returns as JSON
        DashboardResponse dashboard = reportService.getDashboard();

        // Sales of the last 7 days (both dates included)
        LocalDate today = LocalDate.now();
        LocalDate firstDay = today.minusDays(CHART_DAYS - 1);
        SalesReportResponse lastDays = reportService.getSalesReport(firstDay, today);

        // Start every day at zero, so a day without sales still gets a bar
        Map<LocalDate, BigDecimal> totalPerDay = new LinkedHashMap<>();
        for (int offset = 0; offset < CHART_DAYS; offset++) {
            totalPerDay.put(firstDay.plusDays(offset), BigDecimal.ZERO);
        }
        for (SaleResponse sale : lastDays.getSales()) {
            LocalDate day = sale.getSaleDate().toLocalDate();
            totalPerDay.put(day, totalPerDay.get(day).add(sale.getTotalAmount()));
        }

        // The chart reads left to right, from the oldest day to today
        List<String> chartLabels = new ArrayList<>();
        List<Double> chartValues = new ArrayList<>();
        BigDecimal weekTotal = BigDecimal.ZERO;
        for (Map.Entry<LocalDate, BigDecimal> entry : totalPerDay.entrySet()) {
            chartLabels.add(entry.getKey().format(CHART_FORMAT));
            chartValues.add(entry.getValue().doubleValue());
            weekTotal = weekTotal.add(entry.getValue());
        }

        model.addAttribute("dashboard", dashboard);
        model.addAttribute("chartLabels", chartLabels);
        model.addAttribute("chartValues", chartValues);
        model.addAttribute("chartTotal", weekTotal);
        return "index"; // templates/index.html
    }
}