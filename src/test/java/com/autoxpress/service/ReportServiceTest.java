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
import com.autoxpress.entity.Customer;
import com.autoxpress.entity.PaymentStatus;
import com.autoxpress.entity.Product;
import com.autoxpress.entity.ProductCategory;
import com.autoxpress.entity.Sale;
import com.autoxpress.exception.BusinessRuleException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private SaleService saleService;

    @Mock
    private InventoryService inventoryService;

    @Mock
    private PaymentService paymentService;

    @Mock
    private ClinicManagementService clinicManagementService;

    @Mock
    private ClinicPaymentService clinicPaymentService;

    @InjectMocks
    private ReportService reportService;

    // ---------- Dashboard ----------

    @Test
    void getDashboard_asksForTodayAndThisMonthRanges() {
        reportService.getDashboard();

        // The service asks for sales totals twice: first for today, then for this month
        ArgumentCaptor<LocalDateTime> startCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        ArgumentCaptor<LocalDateTime> endCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(saleService, times(2)).getTotalSalesBetween(startCaptor.capture(), endCaptor.capture());

        LocalDateTime startOfToday = LocalDate.now().atStartOfDay();
        assertEquals(startOfToday, startCaptor.getAllValues().get(0));
        assertEquals(startOfToday.plusDays(1), endCaptor.getAllValues().get(0));

        LocalDateTime startOfMonth = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        assertEquals(startOfMonth, startCaptor.getAllValues().get(1));
        assertEquals(startOfMonth.plusMonths(1), endCaptor.getAllValues().get(1));
    }

    @Test
    void getDashboard_combinesTheFiguresFromTheServices() {
        // First call = today, second call = this month
        when(saleService.getTotalSalesBetween(any(), any()))
                .thenReturn(new BigDecimal("500000.00"), new BigDecimal("2500000.00"));
        when(inventoryService.getTotalUnitsInStock()).thenReturn(42L);

        List<ProductResponse> lowStock = new ArrayList<>();
        lowStock.add(createProductResponse("Brake pads", ProductCategory.SPARE_PART, 1, 5, "50000.00"));
        lowStock.add(createProductResponse("Used tyre 195/65R15", ProductCategory.USED_TYRE, 0, 2, "80000.00"));
        when(inventoryService.getLowStockProducts()).thenReturn(lowStock);

        when(paymentService.getTotalOutstandingCredit()).thenReturn(new BigDecimal("1200000.00"));
        when(clinicManagementService.getTotalJobCount()).thenReturn(7L);
        when(clinicPaymentService.getTotalRevenue()).thenReturn(new BigDecimal("85000.00"));

        List<SaleResponse> recentSales = new ArrayList<>();
        recentSales.add(createSaleResponse(1L, "Mukasa Auto Garage", "100000.00", "100000.00"));
        when(saleService.getRecentSales()).thenReturn(recentSales);

        DashboardResponse dashboard = reportService.getDashboard();

        assertEquals(0, new BigDecimal("500000.00").compareTo(dashboard.getSalesToday()));
        assertEquals(0, new BigDecimal("2500000.00").compareTo(dashboard.getSalesThisMonth()));
        assertEquals(42L, dashboard.getTotalUnitsInStock());
        assertEquals(2, dashboard.getLowStockCount());
        assertEquals(0, new BigDecimal("1200000.00").compareTo(dashboard.getTotalOutstandingCredit()));
        assertEquals(7L, dashboard.getClinicJobCount());
        assertEquals(0, new BigDecimal("85000.00").compareTo(dashboard.getClinicRevenue()));
        assertEquals(1, dashboard.getRecentSales().size());
    }

    // ---------- Sales report ----------

    @Test
    void getSalesReport_withoutDates_defaultsToThisMonthUntilToday() {
        SalesReportResponse report = reportService.getSalesReport(null, null);

        assertEquals(LocalDate.now(), report.getToDate());
        assertEquals(LocalDate.now().withDayOfMonth(1), report.getFromDate());
        assertEquals(0, report.getNumberOfSales());
        assertEquals(0, BigDecimal.ZERO.compareTo(report.getTotalSales()));
    }

    @Test
    void getSalesReport_countsSalesByPaymentStatusAndAddsUpTotals() {
        List<SaleResponse> sales = new ArrayList<>();
        sales.add(createSaleResponse(1L, "Mukasa Auto Garage", "100000.00", "100000.00")); // fully paid
        sales.add(createSaleResponse(2L, "Namatovu Sarah", "200000.00", "50000.00"));       // partly paid
        sales.add(createSaleResponse(3L, "Okello James", "300000.00", "0.00"));             // unpaid
        when(saleService.getSalesBetween(any(), any())).thenReturn(sales);

        SalesReportResponse report = reportService.getSalesReport(
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 4));

        assertEquals(3, report.getNumberOfSales());
        assertEquals(0, new BigDecimal("600000.00").compareTo(report.getTotalSales()));
        assertEquals(0, new BigDecimal("150000.00").compareTo(report.getTotalPaid()));
        assertEquals(0, new BigDecimal("450000.00").compareTo(report.getTotalOutstanding()));
        assertEquals(1, report.getFullyPaidCount());
        assertEquals(1, report.getPartiallyPaidCount());
        assertEquals(1, report.getUnpaidCount());

        // The 'to' date is included, so the exclusive end is the start of 5 December
        verify(saleService).getSalesBetween(
                LocalDateTime.of(2026, 12, 1, 0, 0), LocalDateTime.of(2026, 12, 5, 0, 0));
    }

    @Test
    void getSalesReport_whenFromIsAfterTo_throwsAndLoadsNothing() {
        assertThrows(BusinessRuleException.class, () -> reportService.getSalesReport(
                LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 1)));

        verify(saleService, never()).getSalesBetween(any(), any());
    }

    @Test
    void getSalesReport_whenRangeIsTooLong_throwsAndLoadsNothing() {
        assertThrows(BusinessRuleException.class, () -> reportService.getSalesReport(
                LocalDate.of(2025, 1, 1), LocalDate.of(2026, 12, 4)));

        verify(saleService, never()).getSalesBetween(any(), any());
    }

    // ---------- Credit report ----------

    @Test
    void getCreditReport_groupsOutstandingInvoicesByCustomer() {
        // Customer 1 has two invoices with a balance, customer 2 has one
        List<SaleResponse> outstanding = new ArrayList<>();
        outstanding.add(createSaleResponse(1L, "Mukasa Auto Garage", "100000.00", "60000.00")); // owes 40,000
        outstanding.add(createSaleResponse(2L, "Namatovu Sarah", "50000.00", "25000.00"));      // owes 25,000
        outstanding.add(createSaleResponse(1L, "Mukasa Auto Garage", "80000.00", "20000.00")); // owes 60,000
        when(saleService.getSalesWithBalance()).thenReturn(outstanding);

        CreditReportResponse report = reportService.getCreditReport();

        assertEquals(0, new BigDecimal("125000.00").compareTo(report.getTotalOutstanding()));
        assertEquals(2, report.getCustomersWithBalance());
        assertEquals(3, report.getInvoicesWithBalance());

        // The customer with the oldest unpaid invoice comes first
        CustomerCreditResponse first = report.getCustomers().get(0);
        assertEquals("Mukasa Auto Garage", first.getCustomerName());
        assertEquals(2, first.getInvoicesWithBalance());
        assertEquals(0, new BigDecimal("100000.00").compareTo(first.getOutstandingBalance()));

        CustomerCreditResponse second = report.getCustomers().get(1);
        assertEquals("Namatovu Sarah", second.getCustomerName());
        assertEquals(0, new BigDecimal("25000.00").compareTo(second.getOutstandingBalance()));
    }

    // ---------- Inventory report ----------

    @Test
    void getInventoryReport_calculatesCountsAndStockValue() {
        List<ProductResponse> allProducts = new ArrayList<>();
        allProducts.add(createProductResponse("Michelin 205/55R16", ProductCategory.NEW_TYRE, 10, 4, "100000.00"));
        allProducts.add(createProductResponse("Used tyre 195/65R15", ProductCategory.USED_TYRE, 0, 2, "50000.00"));
        allProducts.add(createProductResponse("Brake pads", ProductCategory.SPARE_PART, 3, 5, "20000.50"));
        when(inventoryService.getStockLevels()).thenReturn(allProducts);

        // The used tyre and the brake pads are at or below their reorder level
        List<ProductResponse> lowStock = new ArrayList<>();
        lowStock.add(allProducts.get(1));
        lowStock.add(allProducts.get(2));
        when(inventoryService.getLowStockProducts()).thenReturn(lowStock);

        InventoryReportResponse report = reportService.getInventoryReport();

        assertEquals(3, report.getTotalProducts());
        assertEquals(13L, report.getTotalUnitsInStock());
        assertEquals(2, report.getLowStockCount());
        assertEquals(1, report.getOutOfStockCount());
        // 10 x 100,000.00 + 0 x 50,000.00 + 3 x 20,000.50 = 1,060,001.50
        assertEquals(0, new BigDecimal("1060001.50").compareTo(report.getStockValueAtSellingPrice()));
        assertEquals(10L, report.getUnitsByCategory().get("NEW_TYRE"));
        assertEquals(0L, report.getUnitsByCategory().get("USED_TYRE"));
        assertEquals(3L, report.getUnitsByCategory().get("SPARE_PART"));
    }

    // ---------- Clinic report ----------

    @Test
    void getClinicReport_outstandingIsBilledMinusRevenue() {
        when(clinicManagementService.getTotalJobCount()).thenReturn(5L);
        // The service asks for every status, so every status needs an answer
        when(clinicManagementService.getJobCountByStatus(ClinicJobStatus.RECEIVED)).thenReturn(2L);
        when(clinicManagementService.getJobCountByStatus(ClinicJobStatus.IN_PROGRESS)).thenReturn(0L);
        when(clinicManagementService.getJobCountByStatus(ClinicJobStatus.COMPLETED)).thenReturn(0L);
        when(clinicManagementService.getJobCountByStatus(ClinicJobStatus.COLLECTED)).thenReturn(3L);
        when(clinicManagementService.getJobCountByStatus(ClinicJobStatus.CANCELLED)).thenReturn(0L);
        when(clinicManagementService.getTotalBilled()).thenReturn(new BigDecimal("100000.00"));
        when(clinicPaymentService.getTotalRevenue()).thenReturn(new BigDecimal("70000.00"));

        ClinicReportResponse report = reportService.getClinicReport();

        assertEquals(5L, report.getTotalJobs());
        assertEquals(2L, report.getJobsByStatus().get("RECEIVED"));
        assertEquals(0L, report.getJobsByStatus().get("IN_PROGRESS"));
        assertEquals(3L, report.getJobsByStatus().get("COLLECTED"));
        assertEquals(0, new BigDecimal("30000.00").compareTo(report.getOutstandingBalance()));
    }

    // ---------- Helpers ----------

    private ProductResponse createProductResponse(String name, ProductCategory category,
                                                  int quantity, int reorderLevel, String price) {
        Product product = new Product();
        product.setName(name);
        product.setCategory(category);
        product.setQuantityInStock(quantity);
        product.setReorderLevel(reorderLevel);
        product.setSellingPrice(new BigDecimal(price));
        return new ProductResponse(product);
    }

    private SaleResponse createSaleResponse(Long customerId, String customerName,
                                            String total, String paid) {
        Customer customer = new Customer();
        // Entities have no setId (ids come from the database), so the test sets it directly
        ReflectionTestUtils.setField(customer, "id", customerId);
        customer.setName(customerName);

        BigDecimal totalAmount = new BigDecimal(total);
        BigDecimal amountPaid = new BigDecimal(paid);

        Sale sale = new Sale();
        sale.setCustomer(customer);
        sale.setInvoiceNumber("INV-TEST");
        sale.setTotalAmount(totalAmount);

        return new SaleResponse(sale, amountPaid, totalAmount.subtract(amountPaid),
                PaymentStatus.calculate(totalAmount, amountPaid));
    }
}