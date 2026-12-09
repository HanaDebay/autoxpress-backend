package com.autoxpress.controller;

import com.autoxpress.dto.ClinicReportResponse;
import com.autoxpress.dto.CreditReportResponse;
import com.autoxpress.dto.DashboardResponse;
import com.autoxpress.dto.InventoryReportResponse;
import com.autoxpress.dto.SalesReportResponse;
import com.autoxpress.service.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

// Read-only endpoints: there are no POST, PUT or DELETE methods here
@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    // GET /api/reports/dashboard
    @GetMapping("/dashboard")
    public DashboardResponse getDashboard() {
        return reportService.getDashboard();
    }

    // GET /api/reports/sales                                   this month so far
    // GET /api/reports/sales?from=2026-12-01&to=2026-12-31     a chosen period (both dates included)
    // @DateTimeFormat tells Spring to read dates written as yyyy-MM-dd
    @GetMapping("/sales")
    public SalesReportResponse getSalesReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.getSalesReport(from, to);
    }

    // GET /api/reports/inventory
    @GetMapping("/inventory")
    public InventoryReportResponse getInventoryReport() {
        return reportService.getInventoryReport();
    }

    // GET /api/reports/credit
    @GetMapping("/credit")
    public CreditReportResponse getCreditReport() {
        return reportService.getCreditReport();
    }

    // GET /api/reports/clinic
    @GetMapping("/clinic")
    public ClinicReportResponse getClinicReport() {
        return reportService.getClinicReport();
    }
}