package com.autoxpress.web;

import com.autoxpress.TestSecurityConfig;
import com.autoxpress.dto.ClinicPaymentResponse;
import com.autoxpress.dto.ClinicReportResponse;
import com.autoxpress.dto.InventoryReportResponse;
import com.autoxpress.dto.PaymentResponse;
import com.autoxpress.dto.ProductResponse;
import com.autoxpress.dto.SaleResponse;
import com.autoxpress.dto.SalesReportResponse;
import com.autoxpress.entity.ClinicJob;
import com.autoxpress.entity.ClinicPayment;
import com.autoxpress.entity.Customer;
import com.autoxpress.entity.Payment;
import com.autoxpress.entity.PaymentMethod;
import com.autoxpress.entity.PaymentStatus;
import com.autoxpress.entity.Product;
import com.autoxpress.entity.ProductCategory;
import com.autoxpress.entity.Sale;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.service.ClinicPaymentService;
import com.autoxpress.service.InventoryService;
import com.autoxpress.service.PaymentService;
import com.autoxpress.service.ReportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(ReportWebController.class)
@Import(TestSecurityConfig.class)
class ReportWebControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReportService reportService;

    @MockitoBean
    private InventoryService inventoryService;

    @MockitoBean
    private PaymentService paymentService;

    @MockitoBean
    private ClinicPaymentService clinicPaymentService;

    @Test
    void showReports_rendersTheHubWithACardForEveryReport() throws Exception {
        mockMvc.perform(get("/reports"))
                .andExpect(status().isOk())
                .andExpect(view().name("reports"))
                .andExpect(content().string(containsString("Daily sales")))
                .andExpect(content().string(containsString("Monthly sales")))
                .andExpect(content().string(containsString("Customer credit balances")))
                .andExpect(content().string(containsString("Tire clinic revenue")));
    }

    @Test
    void showSalesReport_withoutDates_showsTheSalesAndTheDayByDayFigures() throws Exception {
        List<SaleResponse> sales = new ArrayList<>();
        sales.add(createSaleResponse(5L, "INV-20261203-0001", "1650000.00", "1650000.00",
                LocalDateTime.of(2026, 12, 3, 10, 15)));
        sales.add(createSaleResponse(4L, "INV-20261201-0001", "180000.00", "180000.00",
                LocalDateTime.of(2026, 12, 1, 14, 40)));
        when(reportService.getSalesReport(null, null)).thenReturn(
                createSalesReport(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 12),
                        sales, "1830000.00", "1830000.00"));

        mockMvc.perform(get("/reports/sales"))
                .andExpect(status().isOk())
                .andExpect(view().name("report-sales"))
                .andExpect(content().string(containsString("INV-20261203-0001")))
                .andExpect(content().string(containsString("INV-20261201-0001")))
                .andExpect(content().string(containsString("1,830,000")))
                // two different days, so two bars in the chart
                .andExpect(model().attribute("chartLabels", hasSize(2)))
                .andExpect(model().attribute("dailyLines", hasSize(2)));
    }

    @Test
    void showSalesReport_forToday_asksTheServiceForTodayOnly() throws Exception {
        when(reportService.getSalesReport(any(), any())).thenReturn(
                createSalesReport(LocalDate.now(), LocalDate.now(), new ArrayList<>(), "0.00", "0.00"));

        mockMvc.perform(get("/reports/sales").param("period", "TODAY"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No sales were made in this period")));

        verify(reportService).getSalesReport(LocalDate.now(), LocalDate.now());
    }

    @Test
    void showSalesReport_withDatesInTheWrongOrder_showsTheMessageAndThisMonthInstead() throws Exception {
        when(reportService.getSalesReport(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 1)))
                .thenThrow(new BusinessRuleException("The from date cannot be after the to date"));
        when(reportService.getSalesReport(null, null)).thenReturn(
                createSalesReport(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 12),
                        new ArrayList<>(), "0.00", "0.00"));

        mockMvc.perform(get("/reports/sales")
                        .param("from", "2026-12-10")
                        .param("to", "2026-12-01"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("cannot be after the to date")));
    }

    @Test
    void showInventoryReport_showsTheSummaryTheLowStockAndAllProducts() throws Exception {
        ProductResponse brakePads = createProductResponse(6L, "Brake pads front (Toyota Corolla)", 2, 6);
        ProductResponse oilFilter = createProductResponse(7L, "Oil filter (Toyota)", 50, 10);

        List<ProductResponse> lowStock = new ArrayList<>();
        lowStock.add(brakePads);
        Map<String, Long> unitsByCategory = new LinkedHashMap<>();
        unitsByCategory.put("SPARE_PART", 52L);

        InventoryReportResponse summary = new InventoryReportResponse();
        summary.setTotalProducts(2);
        summary.setTotalUnitsInStock(52);
        summary.setLowStockCount(1);
        summary.setOutOfStockCount(0);
        summary.setStockValueAtSellingPrice(new BigDecimal("24960000.00"));
        summary.setUnitsByCategory(unitsByCategory);
        summary.setLowStockProducts(lowStock);
        when(reportService.getInventoryReport()).thenReturn(summary);

        List<ProductResponse> allProducts = new ArrayList<>();
        allProducts.add(brakePads);
        allProducts.add(oilFilter);
        when(inventoryService.getStockLevels()).thenReturn(allProducts);

        mockMvc.perform(get("/reports/inventory"))
                .andExpect(status().isOk())
                .andExpect(view().name("report-inventory"))
                .andExpect(content().string(containsString("24,960,000")))
                .andExpect(content().string(containsString("Brake pads front (Toyota Corolla)")))
                .andExpect(content().string(containsString("Oil filter (Toyota)")))
                .andExpect(content().string(containsString("Spare part")));
    }

    @Test
    void showPaymentsReport_keepsOnlyThePaymentsInTheChosenDates() throws Exception {
        List<PaymentResponse> payments = new ArrayList<>();
        payments.add(createPaymentResponse("REF-OUT-1", "999999.00", PaymentMethod.CASH,
                LocalDateTime.of(2026, 11, 28, 9, 0)));                  // before the period
        payments.add(createPaymentResponse("REF-IN-1", "100000.00", PaymentMethod.CASH,
                LocalDateTime.of(2026, 12, 1, 0, 0)));                   // the first moment of the period
        payments.add(createPaymentResponse("REF-IN-2", "250000.00", PaymentMethod.MOBILE_MONEY,
                LocalDateTime.of(2026, 12, 5, 23, 59, 59)));             // the last moment of the period
        payments.add(createPaymentResponse("REF-OUT-2", "888888.00", PaymentMethod.CASH,
                LocalDateTime.of(2026, 12, 6, 0, 0)));                   // just after the period
        when(paymentService.getAllPayments()).thenReturn(payments);

        mockMvc.perform(get("/reports/payments")
                        .param("from", "2026-12-01")
                        .param("to", "2026-12-05"))
                .andExpect(status().isOk())
                .andExpect(view().name("report-payments"))
                .andExpect(content().string(containsString("REF-IN-1")))
                .andExpect(content().string(containsString("REF-IN-2")))
                .andExpect(content().string(not(containsString("REF-OUT-1"))))
                .andExpect(content().string(not(containsString("REF-OUT-2"))))
                .andExpect(content().string(containsString("350,000")))
                .andExpect(model().attribute("payments", hasSize(2)));
    }

    @Test
    void showPaymentsReport_withAMethod_keepsOnlyThatMethod() throws Exception {
        List<PaymentResponse> payments = new ArrayList<>();
        payments.add(createPaymentResponse("REF-CASH", "100000.00", PaymentMethod.CASH,
                LocalDateTime.of(2026, 12, 2, 10, 0)));
        payments.add(createPaymentResponse("REF-MOBILE", "250000.00", PaymentMethod.MOBILE_MONEY,
                LocalDateTime.of(2026, 12, 2, 11, 0)));
        when(paymentService.getAllPayments()).thenReturn(payments);

        mockMvc.perform(get("/reports/payments")
                        .param("from", "2026-12-01")
                        .param("to", "2026-12-05")
                        .param("method", "CASH"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("REF-CASH")))
                .andExpect(content().string(not(containsString("REF-MOBILE"))));
    }

    @Test
    void showPaymentsReport_withDatesInTheWrongOrder_showsAMessage() throws Exception {
        when(paymentService.getAllPayments()).thenReturn(new ArrayList<>());

        mockMvc.perform(get("/reports/payments")
                        .param("from", "2026-12-10")
                        .param("to", "2026-12-01"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("cannot be after the to date")));
    }

    @Test
    void showClinicReport_showsTheAllTimeFiguresAndTheRevenueOfThePeriod() throws Exception {
        Map<String, Long> jobsByStatus = new LinkedHashMap<>();
        jobsByStatus.put("RECEIVED", 1L);
        jobsByStatus.put("COLLECTED", 2L);

        ClinicReportResponse report = new ClinicReportResponse();
        report.setTotalJobs(3);
        report.setJobsByStatus(jobsByStatus);
        report.setTotalBilled(new BigDecimal("139000.00"));
        report.setRevenueReceived(new BigDecimal("104000.00"));
        report.setOutstandingBalance(new BigDecimal("35000.00"));
        when(reportService.getClinicReport()).thenReturn(report);

        List<ClinicPaymentResponse> payments = new ArrayList<>();
        payments.add(createClinicPaymentResponse("CREF-OUT", "50000.00",
                LocalDateTime.of(2026, 11, 25, 11, 30)));                // before the period
        payments.add(createClinicPaymentResponse("CREF-IN", "10000.00",
                LocalDateTime.of(2026, 12, 2, 10, 10)));                 // in the period
        when(clinicPaymentService.getAllPayments()).thenReturn(payments);

        mockMvc.perform(get("/reports/clinic")
                        .param("from", "2026-12-01")
                        .param("to", "2026-12-12"))
                .andExpect(status().isOk())
                .andExpect(view().name("report-clinic"))
                .andExpect(content().string(containsString("CREF-IN")))
                .andExpect(content().string(not(containsString("CREF-OUT"))))
                .andExpect(content().string(containsString("139,000")))
                .andExpect(content().string(containsString("104,000")))
                .andExpect(content().string(containsString("35,000")))
                .andExpect(content().string(containsString("10,000")));
    }

    // ----- helpers that build the objects the services would return -----

    private SalesReportResponse createSalesReport(LocalDate from, LocalDate to, List<SaleResponse> sales,
                                                  String total, String paid) {
        BigDecimal totalSales = new BigDecimal(total);
        BigDecimal totalPaid = new BigDecimal(paid);

        SalesReportResponse report = new SalesReportResponse();
        report.setFromDate(from);
        report.setToDate(to);
        report.setNumberOfSales(sales.size());
        report.setTotalSales(totalSales);
        report.setTotalPaid(totalPaid);
        report.setTotalOutstanding(totalSales.subtract(totalPaid));
        report.setFullyPaidCount(sales.size());
        report.setSales(sales);
        return report;
    }

    private SaleResponse createSaleResponse(long id, String invoiceNumber, String total, String paid,
                                            LocalDateTime saleDate) {
        Customer customer = new Customer();
        ReflectionTestUtils.setField(customer, "id", 1L);
        customer.setName("Mukasa Auto Garage");

        BigDecimal totalAmount = new BigDecimal(total);
        BigDecimal amountPaid = new BigDecimal(paid);

        Sale sale = new Sale();
        ReflectionTestUtils.setField(sale, "id", id);
        sale.setInvoiceNumber(invoiceNumber);
        sale.setCustomer(customer);
        sale.setTotalAmount(totalAmount);
        sale.setSaleDate(saleDate);

        return new SaleResponse(sale, amountPaid, totalAmount.subtract(amountPaid),
                PaymentStatus.calculate(totalAmount, amountPaid));
    }

    private ProductResponse createProductResponse(long id, String name, int quantity, int reorderLevel) {
        Product product = new Product();
        ReflectionTestUtils.setField(product, "id", id);
        product.setName(name);
        product.setCategory(ProductCategory.SPARE_PART);
        product.setSellingPrice(new BigDecimal("85000.00"));
        product.setQuantityInStock(quantity);
        product.setReorderLevel(reorderLevel);
        return new ProductResponse(product);
    }

    private PaymentResponse createPaymentResponse(String reference, String amount, PaymentMethod method,
                                                  LocalDateTime paidAt) {
        Sale sale = new Sale();
        ReflectionTestUtils.setField(sale, "id", 8L);
        sale.setInvoiceNumber("INV-20261201-0001");

        Payment payment = new Payment();
        payment.setSale(sale);
        payment.setAmountPaid(new BigDecimal(amount));
        payment.setPaymentMethod(method);
        payment.setPaymentDate(paidAt);
        payment.setReferenceNumber(reference);
        return new PaymentResponse(payment);
    }

    private ClinicPaymentResponse createClinicPaymentResponse(String reference, String amount,
                                                              LocalDateTime paidAt) {
        ClinicJob job = new ClinicJob();
        ReflectionTestUtils.setField(job, "id", 3L);
        job.setJobNumber("JOB-20261202-0001");

        ClinicPayment payment = new ClinicPayment();
        payment.setClinicJob(job);
        payment.setAmountPaid(new BigDecimal(amount));
        payment.setPaymentMethod(PaymentMethod.CASH);
        payment.setPaymentDate(paidAt);
        payment.setReferenceNumber(reference);
        return new ClinicPaymentResponse(payment);
    }
}