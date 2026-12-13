package com.autoxpress.web;

import com.autoxpress.TestSecurityConfig;
import com.autoxpress.dto.DashboardResponse;
import com.autoxpress.dto.SaleResponse;
import com.autoxpress.dto.SalesReportResponse;
import com.autoxpress.entity.Customer;
import com.autoxpress.entity.PaymentStatus;
import com.autoxpress.entity.Sale;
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
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(DashboardWebController.class)
@Import(TestSecurityConfig.class)
class DashboardWebControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReportService reportService;

    @Test
    void showDashboard_showsTheCardsAndASevenDayChartWithZeroForEmptyDays() throws Exception {
        DashboardResponse dashboard = new DashboardResponse();
        dashboard.setSalesToday(new BigDecimal("350000.00"));
        dashboard.setSalesThisMonth(new BigDecimal("4730000.00"));
        dashboard.setTotalOutstandingCredit(new BigDecimal("3410000.00"));
        dashboard.setClinicRevenue(new BigDecimal("104000.00"));
        dashboard.setTotalUnitsInStock(214);
        dashboard.setLowStockCount(2);
        dashboard.setClinicJobCount(6);
        when(reportService.getDashboard()).thenReturn(dashboard);

        // Two sales in the last 7 days: one today and one two days ago
        List<SaleResponse> sales = new ArrayList<>();
        sales.add(createSaleResponse(2L, "INV-TODAY", "350000.00", LocalDateTime.now()));
        sales.add(createSaleResponse(1L, "INV-EARLIER", "300000.00", LocalDateTime.now().minusDays(2)));
        SalesReportResponse week = new SalesReportResponse();
        week.setSales(sales);
        when(reportService.getSalesReport(any(), any())).thenReturn(week);

        mockMvc.perform(get("/dashboard"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"))
                // the cards
                .andExpect(content().string(containsString("4,730,000")))
                .andExpect(content().string(containsString("3,410,000")))
                // the chart: always 7 days, and the week total is the sum of both sales
                .andExpect(model().attribute("chartLabels", hasSize(7)))
                .andExpect(model().attribute("chartValues", hasSize(7)))
                .andExpect(content().string(containsString("650,000")));

        // The chart asked for exactly the last 7 days
        verify(reportService).getSalesReport(LocalDate.now().minusDays(6), LocalDate.now());
    }

    private SaleResponse createSaleResponse(long id, String invoiceNumber, String total, LocalDateTime saleDate) {
        Customer customer = new Customer();
        ReflectionTestUtils.setField(customer, "id", 1L);
        customer.setName("Mukasa Auto Garage");

        BigDecimal totalAmount = new BigDecimal(total);

        Sale sale = new Sale();
        ReflectionTestUtils.setField(sale, "id", id);
        sale.setInvoiceNumber(invoiceNumber);
        sale.setCustomer(customer);
        sale.setTotalAmount(totalAmount);
        sale.setSaleDate(saleDate);

        return new SaleResponse(sale, totalAmount, BigDecimal.ZERO, PaymentStatus.FULLY_PAID);
    }
}