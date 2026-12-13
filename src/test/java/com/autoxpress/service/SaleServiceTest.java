package com.autoxpress.service;

import com.autoxpress.dto.SaleItemRequest;
import com.autoxpress.dto.SaleRequest;
import com.autoxpress.dto.SaleResponse;
import com.autoxpress.entity.Customer;
import com.autoxpress.entity.MovementType;
import com.autoxpress.entity.PaymentMethod;
import com.autoxpress.entity.PaymentStatus;
import com.autoxpress.entity.Product;
import com.autoxpress.entity.Sale;
import com.autoxpress.exception.InsufficientStockException;
import com.autoxpress.repository.SaleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SaleServiceTest {

    @Mock
    private SaleRepository saleRepository;

    @Mock
    private CustomerService customerService;

    @Mock
    private ProductService productService;

    @Mock
    private InventoryService inventoryService;

    @Mock
    private PaymentService paymentService;

    @InjectMocks
    private SaleService saleService;

    @Test
    void createSale_calculatesTotalsSnapshotsPriceAndDeductsStock() {
        // Arrange: a customer and a tyre selling at 350,000.00 with 10 in stock
        Customer customer = createCustomer();
        Product tyre = createProduct("Michelin 205/55R16", "350000.00", 10);
        when(customerService.findCustomerOrThrow(1L)).thenReturn(customer);
        when(productService.findProductOrThrow(10L)).thenReturn(tyre);
        when(saleRepository.countByInvoiceNumberStartingWith(anyString())).thenReturn(0L);
        when(saleRepository.save(any(Sale.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(paymentService.getAmountPaid(any())).thenReturn(BigDecimal.ZERO);

        SaleRequest request = new SaleRequest();
        request.setCustomerId(1L);
        request.getItems().add(createItemRequest(10L, 2));

        // Act
        SaleResponse response = saleService.createSale(request);

        // Assert: 2 x 350,000.00 = 700,000.00, nothing paid, so UNPAID with the full balance
        assertTrue(response.getInvoiceNumber().startsWith("INV-"));
        assertTrue(response.getInvoiceNumber().endsWith("-0001"));
        assertEquals(0, new BigDecimal("700000.00").compareTo(response.getTotalAmount()));
        assertEquals(0, new BigDecimal("350000.00").compareTo(response.getItems().get(0).getUnitPrice()));
        assertEquals(0, new BigDecimal("700000.00").compareTo(response.getBalance()));
        assertEquals(PaymentStatus.UNPAID, response.getPaymentStatus());

        // Stock was deducted through InventoryService as a SALE movement
        verify(inventoryService).decreaseStock(
                eq(tyre), eq(2), eq(MovementType.SALE), eq("SALE"), any(), anyString());
    }

    @Test
    void createSale_withInitialPayment_recordsItAndShowsPartiallyPaid() {
        // Arrange: same sale, but 300,000.00 is paid at the counter
        Customer customer = createCustomer();
        Product tyre = createProduct("Michelin 205/55R16", "350000.00", 10);
        when(customerService.findCustomerOrThrow(1L)).thenReturn(customer);
        when(productService.findProductOrThrow(10L)).thenReturn(tyre);
        when(saleRepository.countByInvoiceNumberStartingWith(anyString())).thenReturn(0L);
        when(saleRepository.save(any(Sale.class))).thenAnswer(invocation -> invocation.getArgument(0));
        // After the payment is recorded, the sum of payments.js is 300,000.00
        when(paymentService.getAmountPaid(any())).thenReturn(new BigDecimal("300000.00"));

        SaleRequest request = new SaleRequest();
        request.setCustomerId(1L);
        request.getItems().add(createItemRequest(10L, 2));
        request.setInitialPaymentAmount(new BigDecimal("300000.00"));
        request.setInitialPaymentMethod(PaymentMethod.CASH);
        request.setInitialPaymentReference("RCPT-001");

        // Act
        SaleResponse response = saleService.createSale(request);

        // Assert
        verify(paymentService).addPayment(
                any(Sale.class), eq(new BigDecimal("300000.00")), eq(PaymentMethod.CASH), eq("RCPT-001"));
        assertEquals(PaymentStatus.PARTIALLY_PAID, response.getPaymentStatus());
        assertEquals(0, new BigDecimal("400000.00").compareTo(response.getBalance()));
    }

    @Test
    void createSale_whenStockIsInsufficient_failsWithInsufficientStock() {
        // Arrange: only 1 brake pad set in stock, but 5 are requested
        Customer customer = createCustomer();
        Product pads = createProduct("Brake pads", "50000.00", 1);
        when(customerService.findCustomerOrThrow(1L)).thenReturn(customer);
        when(productService.findProductOrThrow(11L)).thenReturn(pads);
        when(saleRepository.countByInvoiceNumberStartingWith(anyString())).thenReturn(0L);
        when(saleRepository.save(any(Sale.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(inventoryService.decreaseStock(any(), anyInt(), any(), any(), any(), any()))
                .thenThrow(new InsufficientStockException("Brake pads", 1, 5));

        SaleRequest request = new SaleRequest();
        request.setCustomerId(1L);
        request.getItems().add(createItemRequest(11L, 5));

        // Act + Assert: the exception reaches the caller. In the running application,
        // @Transactional then rolls back the saved sale.
        assertThrows(InsufficientStockException.class, () -> saleService.createSale(request));
    }

    private Customer createCustomer() {
        Customer customer = new Customer();
        customer.setName("Mukasa Auto Garage");
        return customer;
    }

    private Product createProduct(String name, String price, int stock) {
        Product product = new Product();
        product.setName(name);
        product.setSellingPrice(new BigDecimal(price));
        product.setQuantityInStock(stock);
        return product;
    }

    private SaleItemRequest createItemRequest(Long productId, int quantity) {
        SaleItemRequest item = new SaleItemRequest();
        item.setProductId(productId);
        item.setQuantity(quantity);
        return item;
    }
}