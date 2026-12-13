package com.autoxpress.web;

import com.autoxpress.TestSecurityConfig;
import com.autoxpress.dto.PaymentRequest;
import com.autoxpress.dto.PaymentResponse;
import com.autoxpress.dto.SaleResponse;
import com.autoxpress.entity.Customer;
import com.autoxpress.entity.Payment;
import com.autoxpress.entity.PaymentMethod;
import com.autoxpress.entity.PaymentStatus;
import com.autoxpress.entity.Sale;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.service.PaymentService;
import com.autoxpress.service.SaleService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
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
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(PaymentWebController.class)
@Import(TestSecurityConfig.class)
class PaymentWebControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PaymentService paymentService;

    @MockitoBean
    private SaleService saleService;

    @Test
    void showPayments_listsOpenInvoicesStatusCountsAndHistory() throws Exception {
        List<SaleResponse> sales = new ArrayList<>();
        sales.add(createSaleResponse(8L, "INV-20261209-0001", "700000.00", "300000.00")); // partly paid
        sales.add(createSaleResponse(7L, "INV-20261205-0001", "350000.00", "350000.00")); // fully paid
        when(saleService.getAllSales()).thenReturn(sales);

        List<PaymentResponse> payments = new ArrayList<>();
        payments.add(createPaymentResponse(8L, "INV-20261209-0001", "300000.00", "RCPT-0101"));
        when(paymentService.getAllPayments()).thenReturn(payments);

        mockMvc.perform(get("/payments"))
                .andExpect(status().isOk())
                .andExpect(view().name("payments"))
                .andExpect(model().attribute("openInvoices", hasSize(1)))
                .andExpect(model().attribute("fullyPaidCount", 1))
                .andExpect(model().attribute("partiallyPaidCount", 1))
                .andExpect(model().attribute("unpaidCount", 0))
                // the invoice option shows its balance; the history shows the payment
                .andExpect(content().string(containsString("400,000")))
                .andExpect(content().string(containsString("RCPT-0101")));
    }

    @Test
    void showPayments_forAnInvoiceThatIsNotOpen_showsAMessage() throws Exception {
        List<SaleResponse> sales = new ArrayList<>();
        sales.add(createSaleResponse(8L, "INV-20261209-0001", "700000.00", "300000.00"));
        when(saleService.getAllSales()).thenReturn(sales);
        when(paymentService.getAllPayments()).thenReturn(new ArrayList<>());

        mockMvc.perform(get("/payments").param("saleId", "99"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("no outstanding balance")));
    }

    @Test
    void recordPayment_withValidData_savesAndShowsASuccessMessage() throws Exception {
        when(paymentService.recordPayment(any(PaymentRequest.class)))
                .thenReturn(createPaymentResponse(8L, "INV-20261209-0001", "400000.00", "MM-90002"));

        mockMvc.perform(post("/payments")
                        .param("saleId", "8")
                        .param("amountPaid", "400000")
                        .param("paymentMethod", "MOBILE_MONEY")
                        .param("referenceNumber", "MM-90002"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/payments"))
                .andExpect(flash().attribute("successMessage",
                        "Payment of UGX 400,000 was recorded for invoice INV-20261209-0001"));

        // The form values reached the service correctly
        ArgumentCaptor<PaymentRequest> captor = ArgumentCaptor.forClass(PaymentRequest.class);
        verify(paymentService).recordPayment(captor.capture());
        assertEquals(8L, captor.getValue().getSaleId());
        assertEquals(0, new BigDecimal("400000").compareTo(captor.getValue().getAmountPaid()));
        assertEquals(PaymentMethod.MOBILE_MONEY, captor.getValue().getPaymentMethod());
    }

    @Test
    void recordPayment_withoutAMethod_isRejectedAndKeepsTheInvoiceChosen() throws Exception {
        mockMvc.perform(post("/payments")
                        .param("saleId", "8")
                        .param("amountPaid", "1000"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/payments?saleId=8"))
                .andExpect(flash().attributeExists("errorMessage"));

        verify(paymentService, never()).recordPayment(any(PaymentRequest.class));
    }

    @Test
    void recordPayment_moreThanTheBalance_showsTheBackendMessage() throws Exception {
        String message = "Payment of 900000 is more than the outstanding balance of 400000.00 "
                + "on invoice INV-20261209-0001";
        when(paymentService.recordPayment(any(PaymentRequest.class)))
                .thenThrow(new BusinessRuleException(message));

        mockMvc.perform(post("/payments")
                        .param("saleId", "8")
                        .param("amountPaid", "900000")
                        .param("paymentMethod", "CASH"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/payments?saleId=8"))
                .andExpect(flash().attribute("errorMessage", message));
    }

    // ----- helpers that build the objects the services would return -----

    private SaleResponse createSaleResponse(long id, String invoiceNumber, String total, String paid) {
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

        return new SaleResponse(sale, amountPaid, totalAmount.subtract(amountPaid),
                PaymentStatus.calculate(totalAmount, amountPaid));
    }

    private PaymentResponse createPaymentResponse(long saleId, String invoiceNumber,
                                                  String amount, String reference) {
        Sale sale = new Sale();
        ReflectionTestUtils.setField(sale, "id", saleId);
        sale.setInvoiceNumber(invoiceNumber);

        Payment payment = new Payment();
        payment.setSale(sale);
        payment.setAmountPaid(new BigDecimal(amount));
        payment.setPaymentMethod(PaymentMethod.CASH);
        payment.setReferenceNumber(reference);
        return new PaymentResponse(payment);
    }
}