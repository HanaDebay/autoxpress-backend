package com.autoxpress.web;

import com.autoxpress.TestSecurityConfig;
import com.autoxpress.dto.CreditReportResponse;
import com.autoxpress.dto.CustomerCreditResponse;
import com.autoxpress.dto.SaleResponse;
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
import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(CreditWebController.class)
@Import(TestSecurityConfig.class)
class CreditWebControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReportService reportService;

    @Test
    void showCredit_listsTheCustomersAndTheirInvoices() throws Exception {
        when(reportService.getCreditReport()).thenReturn(createReport());

        mockMvc.perform(get("/credit"))
                .andExpect(status().isOk())
                .andExpect(view().name("credit"))
                .andExpect(content().string(containsString("Kampala Express Taxis Ltd")))
                .andExpect(content().string(containsString("Mukasa Auto Garage")))
                .andExpect(content().string(containsString("INV-20261128-0001")))
                .andExpect(content().string(containsString("INV-20261203-0001")))
                .andExpect(content().string(containsString("1,660,000")));
    }

    @Test
    void showCredit_forOneCustomer_showsOnlyThatCustomersStatement() throws Exception {
        when(reportService.getCreditReport()).thenReturn(createReport());

        mockMvc.perform(get("/credit").param("customerId", "3"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Statement for Kampala Express Taxis Ltd")))
                .andExpect(content().string(containsString("INV-20261128-0001")))
                .andExpect(content().string(not(containsString("INV-20261203-0001"))));
    }

    @Test
    void showCredit_whenNobodyOwesMoney_showsAFriendlyMessage() throws Exception {
        CreditReportResponse emptyReport = new CreditReportResponse();
        emptyReport.setTotalOutstanding(BigDecimal.ZERO);
        when(reportService.getCreditReport()).thenReturn(emptyReport);

        mockMvc.perform(get("/credit"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No customer owes money")));
    }

    // Two customers with one unpaid invoice each, oldest invoice first (like the real report)
    private CreditReportResponse createReport() {
        List<SaleResponse> outstanding = new ArrayList<>();
        outstanding.add(createSaleResponse(3L, "INV-20261128-0001", 3L,
                "Kampala Express Taxis Ltd", "2300000.00", "1500000.00"));   // balance 800,000
        outstanding.add(createSaleResponse(6L, "INV-20261203-0001", 1L,
                "Mukasa Auto Garage", "1860000.00", "1000000.00"));          // balance 860,000

        CustomerCreditResponse kampala = new CustomerCreditResponse(3L, "Kampala Express Taxis Ltd");
        kampala.addInvoice(new BigDecimal("800000.00"));
        CustomerCreditResponse mukasa = new CustomerCreditResponse(1L, "Mukasa Auto Garage");
        mukasa.addInvoice(new BigDecimal("860000.00"));

        List<CustomerCreditResponse> customers = new ArrayList<>();
        customers.add(kampala);
        customers.add(mukasa);

        CreditReportResponse report = new CreditReportResponse();
        report.setTotalOutstanding(new BigDecimal("1660000.00"));
        report.setCustomersWithBalance(2);
        report.setInvoicesWithBalance(2);
        report.setCustomers(customers);
        report.setOutstandingSales(outstanding);
        return report;
    }

    private SaleResponse createSaleResponse(long id, String invoiceNumber, long customerId,
                                            String customerName, String total, String paid) {
        Customer customer = new Customer();
        ReflectionTestUtils.setField(customer, "id", customerId);
        customer.setName(customerName);

        BigDecimal totalAmount = new BigDecimal(total);
        BigDecimal amountPaid = new BigDecimal(paid);

        Sale sale = new Sale();
        ReflectionTestUtils.setField(sale, "id", id);
        sale.setInvoiceNumber(invoiceNumber);
        sale.setCustomer(customer);
        sale.setTotalAmount(totalAmount);

        return new SaleResponse(sale, amountPaid, totalAmount.subtract(amountPaid),
                PaymentStatus.calculate(totalAmount, amountPaid));
    }
}