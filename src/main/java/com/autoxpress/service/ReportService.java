package com.autoxpress.service;

import com.autoxpress.dto.ClinicReportResponse;
import com.autoxpress.dto.CreditReportResponse;
import com.autoxpress.dto.CustomerCreditResponse;
import com.autoxpress.dto.DashboardResponse;
import com.autoxpress.dto.InventoryReportResponse;
import com.autoxpress.dto.ProductResponse;
import com.autoxpress.dto.SaleResponse;
import com.autoxpress.dto.SalesReportResponse;
import com.autoxpress.entity.ClinicJobStatus;
import com.autoxpress.entity.PaymentStatus;
import com.autoxpress.entity.ProductCategory;
import com.autoxpress.exception.BusinessRuleException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Reads figures from the other services. It never changes any data.
// One read-only transaction covers each report, so all numbers in one
// response come from the same snapshot of the database.
@Service
@Transactional(readOnly = true)
public class ReportService {

    // A sales report loads every sale in the range, so the range is limited
    private static final int MAX_REPORT_DAYS = 366;

    private final SaleService saleService;
    private final InventoryService inventoryService;
    private final PaymentService paymentService;
    private final ClinicManagementService clinicManagementService;
    private final ClinicPaymentService clinicPaymentService;

    public ReportService(SaleService saleService,
                         InventoryService inventoryService,
                         PaymentService paymentService,
                         ClinicManagementService clinicManagementService,
                         ClinicPaymentService clinicPaymentService) {
        this.saleService = saleService;
        this.inventoryService = inventoryService;
        this.paymentService = paymentService;
        this.clinicManagementService = clinicManagementService;
        this.clinicPaymentService = clinicPaymentService;
    }

    // ---------- Dashboard ----------

    public DashboardResponse getDashboard() {
        // Date ranges: start INCLUDED, end EXCLUDED
        LocalDate today = LocalDate.now();
        LocalDateTime startOfToday = today.atStartOfDay();
        LocalDateTime startOfTomorrow = startOfToday.plusDays(1);
        LocalDateTime startOfMonth = today.withDayOfMonth(1).atStartOfDay();
        LocalDateTime startOfNextMonth = startOfMonth.plusMonths(1);

        List<ProductResponse> lowStockProducts = inventoryService.getLowStockProducts();

        DashboardResponse dashboard = new DashboardResponse();
        dashboard.setSalesToday(saleService.getTotalSalesBetween(startOfToday, startOfTomorrow));
        dashboard.setSalesThisMonth(saleService.getTotalSalesBetween(startOfMonth, startOfNextMonth));
        dashboard.setTotalUnitsInStock(inventoryService.getTotalUnitsInStock());
        dashboard.setLowStockCount(lowStockProducts.size());
        dashboard.setLowStockProducts(lowStockProducts);
        dashboard.setTotalOutstandingCredit(paymentService.getTotalOutstandingCredit());
        dashboard.setClinicJobCount(clinicManagementService.getTotalJobCount());
        dashboard.setClinicRevenue(clinicPaymentService.getTotalRevenue());
        dashboard.setRecentSales(saleService.getRecentSales());
        return dashboard;
    }

    // ---------- Sales report ----------

    // Both dates are INCLUDED. Without dates the report covers the current month so far.
    public SalesReportResponse getSalesReport(LocalDate from, LocalDate to) {
        LocalDate toDate = to;
        if (toDate == null) {
            toDate = LocalDate.now();
        }
        LocalDate fromDate = from;
        if (fromDate == null) {
            fromDate = toDate.withDayOfMonth(1);
        }

        if (fromDate.isAfter(toDate)) {
            throw new BusinessRuleException("The 'from' date cannot be after the 'to' date");
        }
        // +1 because both the first and the last day are counted
        long daysCovered = ChronoUnit.DAYS.between(fromDate, toDate) + 1;
        if (daysCovered > MAX_REPORT_DAYS) {
            throw new BusinessRuleException(
                    "A report can cover at most " + MAX_REPORT_DAYS + " days");
        }

        // The last day is included, so the exclusive end is the start of the NEXT day
        LocalDateTime start = fromDate.atStartOfDay();
        LocalDateTime end = toDate.plusDays(1).atStartOfDay();
        List<SaleResponse> sales = saleService.getSalesBetween(start, end);

        BigDecimal totalSales = BigDecimal.ZERO;
        BigDecimal totalPaid = BigDecimal.ZERO;
        int fullyPaidCount = 0;
        int partiallyPaidCount = 0;
        int unpaidCount = 0;

        for (SaleResponse sale : sales) {
            totalSales = totalSales.add(sale.getTotalAmount());
            totalPaid = totalPaid.add(sale.getAmountPaid());

            if (sale.getPaymentStatus() == PaymentStatus.FULLY_PAID) {
                fullyPaidCount++;
            } else if (sale.getPaymentStatus() == PaymentStatus.PARTIALLY_PAID) {
                partiallyPaidCount++;
            } else {
                unpaidCount++;
            }
        }

        SalesReportResponse report = new SalesReportResponse();
        report.setFromDate(fromDate);
        report.setToDate(toDate);
        report.setNumberOfSales(sales.size());
        report.setTotalSales(totalSales);
        report.setTotalPaid(totalPaid);
        report.setTotalOutstanding(totalSales.subtract(totalPaid));
        report.setFullyPaidCount(fullyPaidCount);
        report.setPartiallyPaidCount(partiallyPaidCount);
        report.setUnpaidCount(unpaidCount);
        report.setSales(sales);
        return report;
    }

    // ---------- Inventory report ----------

    public InventoryReportResponse getInventoryReport() {
        List<ProductResponse> allProducts = inventoryService.getStockLevels();
        List<ProductResponse> lowStockProducts = inventoryService.getLowStockProducts();

        long totalUnits = 0;
        int outOfStockCount = 0;
        BigDecimal stockValue = BigDecimal.ZERO;

        // Start every category at zero, so a category with no stock still appears
        Map<String, Long> unitsByCategory = new LinkedHashMap<>();
        for (ProductCategory category : ProductCategory.values()) {
            unitsByCategory.put(category.name(), 0L);
        }

        for (ProductResponse product : allProducts) {
            int quantity = product.getQuantityInStock();
            totalUnits += quantity;
            if (quantity == 0) {
                outOfStockCount++;
            }

            // value = selling price x quantity
            BigDecimal productValue = product.getSellingPrice()
                    .multiply(BigDecimal.valueOf(quantity));
            stockValue = stockValue.add(productValue);

            String categoryName = product.getCategory().name();
            unitsByCategory.put(categoryName, unitsByCategory.get(categoryName) + quantity);
        }

        InventoryReportResponse report = new InventoryReportResponse();
        report.setTotalProducts(allProducts.size());
        report.setTotalUnitsInStock(totalUnits);
        report.setLowStockCount(lowStockProducts.size());
        report.setOutOfStockCount(outOfStockCount);
        report.setStockValueAtSellingPrice(stockValue);
        report.setUnitsByCategory(unitsByCategory);
        report.setLowStockProducts(lowStockProducts);
        return report;
    }

    // ---------- Credit report ----------

    public CreditReportResponse getCreditReport() {
        // Every sale that still has a balance, oldest first
        List<SaleResponse> outstandingSales = saleService.getSalesWithBalance();

        // Group the invoices by customer. LinkedHashMap keeps the order in which each
        // customer first appears, so the customer who has owed for the longest comes first.
        Map<Long, CustomerCreditResponse> creditByCustomer = new LinkedHashMap<>();
        BigDecimal totalOutstanding = BigDecimal.ZERO;

        for (SaleResponse sale : outstandingSales) {
            CustomerCreditResponse line = creditByCustomer.get(sale.getCustomerId());
            if (line == null) {
                line = new CustomerCreditResponse(sale.getCustomerId(), sale.getCustomerName());
                creditByCustomer.put(sale.getCustomerId(), line);
            }
            line.addInvoice(sale.getBalance());
            totalOutstanding = totalOutstanding.add(sale.getBalance());
        }

        CreditReportResponse report = new CreditReportResponse();
        report.setTotalOutstanding(totalOutstanding);
        report.setCustomersWithBalance(creditByCustomer.size());
        report.setInvoicesWithBalance(outstandingSales.size());
        report.setCustomers(new ArrayList<>(creditByCustomer.values()));
        report.setOutstandingSales(outstandingSales);
        return report;
    }

    // ---------- Clinic report ----------

    public ClinicReportResponse getClinicReport() {
        Map<String, Long> jobsByStatus = new LinkedHashMap<>();
        for (ClinicJobStatus status : ClinicJobStatus.values()) {
            jobsByStatus.put(status.name(), clinicManagementService.getJobCountByStatus(status));
        }

        BigDecimal totalBilled = clinicManagementService.getTotalBilled();
        BigDecimal revenueReceived = clinicPaymentService.getTotalRevenue();

        ClinicReportResponse report = new ClinicReportResponse();
        report.setTotalJobs(clinicManagementService.getTotalJobCount());
        report.setJobsByStatus(jobsByStatus);
        report.setTotalBilled(totalBilled);
        report.setRevenueReceived(revenueReceived);
        // Cancelled jobs can have no payments.js, so billed minus received is what is still owed
        report.setOutstandingBalance(totalBilled.subtract(revenueReceived));
        return report;
    }
}