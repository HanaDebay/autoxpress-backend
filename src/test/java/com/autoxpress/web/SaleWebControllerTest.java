package com.autoxpress.web;

import com.autoxpress.TestSecurityConfig;
import com.autoxpress.dto.CustomerResponse;
import com.autoxpress.dto.PaymentResponse;
import com.autoxpress.dto.SaleRequest;
import com.autoxpress.dto.SaleResponse;
import com.autoxpress.entity.Customer;
import com.autoxpress.entity.CustomerType;
import com.autoxpress.entity.Payment;
import com.autoxpress.entity.PaymentMethod;
import com.autoxpress.entity.PaymentStatus;
import com.autoxpress.entity.Product;
import com.autoxpress.entity.Sale;
import com.autoxpress.entity.SaleItem;
import com.autoxpress.exception.InsufficientStockException;
import com.autoxpress.exception.ResourceNotFoundException;
import com.autoxpress.service.CustomerService;
import com.autoxpress.service.PaymentService;
import com.autoxpress.service.ProductService;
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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(SaleWebController.class)
@Import(TestSecurityConfig.class)
class SaleWebControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SaleService saleService;

    @MockitoBean
    private CustomerService customerService;

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private PaymentService paymentService;

    @Test
    void showSales_rendersTheHistoryWithTotalsAndStatus() throws Exception {
        List<SaleResponse> sales = new ArrayList<>();
        sales.add(createSaleResponse(8L, "INV-20261209-0001", "700000.00", "300000.00"));
        when(saleService.getAllSales()).thenReturn(sales);

        mockMvc.perform(get("/sales"))
                .andExpect(status().isOk())
                .andExpect(view().name("sales"))
                .andExpect(content().string(containsString("INV-20261209-0001")))
                .andExpect(content().string(containsString("Partially paid")))
                .andExpect(content().string(containsString("700,000")))
                .andExpect(content().string(containsString("400,000")));
    }

    @Test
    void registerSale_buildsTheRequestAndGoesToTheInvoice() throws Exception {
        when(saleService.createSale(any(SaleRequest.class)))
                .thenReturn(createSaleResponse(8L, "INV-20261209-0001", "700000.00", "300000.00"));

        mockMvc.perform(post("/sales")
                        .param("customerId", "1")
                        .param("items[0].productId", "3")
                        .param("items[0].quantity", "2")
                        .param("items[1].productId", "7")
                        .param("items[1].quantity", "1")
                        .param("initialPaymentAmount", "300000")
                        .param("initialPaymentMethod", "CASH")
                        .param("initialPaymentReference", ""))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/sales/8"))
                .andExpect(flash().attributeExists("successMessage"));

        ArgumentCaptor<SaleRequest> captor = ArgumentCaptor.forClass(SaleRequest.class);
        verify(saleService).createSale(captor.capture());
        SaleRequest request = captor.getValue();

        assertEquals(1L, request.getCustomerId());
        assertEquals(2, request.getItems().size());
        assertEquals(3L, request.getItems().get(0).getProductId());
        assertEquals(1, request.getItems().get(1).getQuantity());
        assertEquals(0, new BigDecimal("300000").compareTo(request.getInitialPaymentAmount()));
        assertEquals(PaymentMethod.CASH, request.getInitialPaymentMethod());
        // An empty reference box becomes "no reference"
        assertNull(request.getInitialPaymentReference());
    }

    @Test
    void registerSale_withNoProducts_isRejectedBeforeReachingTheService() throws Exception {
        mockMvc.perform(post("/sales").param("customerId", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/sales"))
                .andExpect(flash().attributeExists("errorMessage"));

        verify(saleService, never()).createSale(any(SaleRequest.class));
    }

    @Test
    void registerSale_whenStockIsShort_showsTheBackendMessage() throws Exception {
        when(saleService.createSale(any(SaleRequest.class)))
                .thenThrow(new InsufficientStockException("Brake pads", 1, 5));

        mockMvc.perform(post("/sales")
                        .param("customerId", "1")
                        .param("items[0].productId", "6")
                        .param("items[0].quantity", "5"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/sales"))
                .andExpect(flash().attribute("errorMessage",
                        "Insufficient stock for 'Brake pads': available 1, requested 5"));
    }

    @Test
    void showInvoice_rendersTheInvoiceWithItsPayments() throws Exception {
        when(saleService.getSaleById(8L))
                .thenReturn(createSaleResponse(8L, "INV-20261209-0001", "700000.00", "300000.00"));
        when(customerService.getCustomerById(1L)).thenReturn(createCustomerResponse());
        List<PaymentResponse> payments = new ArrayList<>();
        payments.add(createPaymentResponse());
        when(paymentService.getPaymentsBySale(8L)).thenReturn(payments);

        mockMvc.perform(get("/sales/8"))
                .andExpect(status().isOk())
                .andExpect(view().name("sale-invoice"))
                .andExpect(content().string(containsString("INV-20261209-0001")))
                .andExpect(content().string(containsString("Mukasa Auto Garage")))
                .andExpect(content().string(containsString("Uganda Limited")))
                .andExpect(content().string(containsString("RCPT-0101")));
    }

    @Test
    void showInvoice_forAnUnknownSale_goesBackToTheListWithAMessage() throws Exception {
        when(saleService.getSaleById(99L)).thenThrow(new ResourceNotFoundException("Sale", 99L));

        mockMvc.perform(get("/sales/99"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/sales"))
                .andExpect(flash().attribute("errorMessage", "Sale with id 99 was not found"));
    }

    // ----- helpers that build the objects the services would return -----

    private SaleResponse createSaleResponse(long id, String invoiceNumber, String total, String paid) {
        Customer customer = new Customer();
        ReflectionTestUtils.setField(customer, "id", 1L);
        customer.setName("Mukasa Auto Garage");

        Product product = new Product();
        ReflectionTestUtils.setField(product, "id", 3L);
        product.setName("Bridgestone Turanza 195/65R15");

        BigDecimal totalAmount = new BigDecimal(total);
        BigDecimal amountPaid = new BigDecimal(paid);

        SaleItem item = new SaleItem();
        item.setProduct(product);
        item.setQuantity(2);
        item.setUnitPrice(new BigDecimal("350000.00"));
        item.setLineTotal(totalAmount);

        Sale sale = new Sale();
        ReflectionTestUtils.setField(sale, "id", id);
        sale.setInvoiceNumber(invoiceNumber);
        sale.setCustomer(customer);
        sale.setTotalAmount(totalAmount);
        sale.addItem(item);

        return new SaleResponse(sale, amountPaid, totalAmount.subtract(amountPaid),
                PaymentStatus.calculate(totalAmount, amountPaid));
    }

    private CustomerResponse createCustomerResponse() {
        Customer customer = new Customer();
        ReflectionTestUtils.setField(customer, "id", 1L);
        customer.setName("Mukasa Auto Garage");
        customer.setCustomerType(CustomerType.ORGANIZATION);
        customer.setPhone("0700123456");
        customer.setAddress("Plot 14, Kisenyi, Kampala");
        return new CustomerResponse(customer);
    }

    private PaymentResponse createPaymentResponse() {
        Sale sale = new Sale();
        ReflectionTestUtils.setField(sale, "id", 8L);
        sale.setInvoiceNumber("INV-20261209-0001");

        Payment payment = new Payment();
        payment.setSale(sale);
        payment.setAmountPaid(new BigDecimal("300000.00"));
        payment.setPaymentMethod(PaymentMethod.CASH);
        payment.setReferenceNumber("RCPT-0101");
        return new PaymentResponse(payment);
    }
}