package com.autoxpress.service;

import com.autoxpress.dto.PaymentRequest;
import com.autoxpress.dto.PaymentResponse;
import com.autoxpress.entity.Payment;
import com.autoxpress.entity.PaymentMethod;
import com.autoxpress.entity.Sale;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.repository.PaymentRepository;
import com.autoxpress.repository.SaleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private SaleRepository saleRepository;

    @InjectMocks
    private PaymentService paymentService;

    @Test
    void recordPayment_whenAmountExceedsBalance_throwsAndSavesNothing() {
        // Arrange: invoice of 100,000.00 with 40,000.00 already paid, so 60,000.00 is owed
        Sale sale = createSale("INV-20261204-0001", "100000.00");
        when(saleRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(sale));
        when(paymentRepository.sumAmountPaidBySaleId(any())).thenReturn(new BigDecimal("40000.00"));

        // Act + Assert: paying 70,000.00 must be rejected
        assertThrows(BusinessRuleException.class,
                () -> paymentService.recordPayment(createRequest("70000.00")));
        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void recordPayment_whenAmountEqualsBalance_savesThePayment() {
        // Arrange: 60,000.00 is still owed
        Sale sale = createSale("INV-20261204-0001", "100000.00");
        when(saleRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(sale));
        when(paymentRepository.sumAmountPaidBySaleId(any())).thenReturn(new BigDecimal("40000.00"));
        when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act: pay the exact balance
        PaymentResponse response = paymentService.recordPayment(createRequest("60000.00"));

        // Assert
        assertEquals(0, new BigDecimal("60000.00").compareTo(response.getAmountPaid()));
        assertEquals("INV-20261204-0001", response.getInvoiceNumber());
    }

    @Test
    void getAmountPaid_whenThereAreNoPayments_returnsZero() {
        // SUM returns null when there are no rows; the service must turn that into zero
        when(paymentRepository.sumAmountPaidBySaleId(5L)).thenReturn(null);

        BigDecimal paid = paymentService.getAmountPaid(5L);

        assertEquals(0, BigDecimal.ZERO.compareTo(paid));
    }

    @Test
    void getTotalOutstandingCredit_isTotalSalesMinusTotalPayments() {
        when(saleRepository.sumAllTotalAmount()).thenReturn(new BigDecimal("1000000.00"));
        when(paymentRepository.sumAllAmountPaid()).thenReturn(new BigDecimal("400000.00"));

        BigDecimal credit = paymentService.getTotalOutstandingCredit();

        assertEquals(0, new BigDecimal("600000.00").compareTo(credit));
    }

    private Sale createSale(String invoiceNumber, String totalAmount) {
        Sale sale = new Sale();
        sale.setInvoiceNumber(invoiceNumber);
        sale.setTotalAmount(new BigDecimal(totalAmount));
        return sale;
    }

    private PaymentRequest createRequest(String amount) {
        PaymentRequest request = new PaymentRequest();
        request.setSaleId(1L);
        request.setAmountPaid(new BigDecimal(amount));
        request.setPaymentMethod(PaymentMethod.CASH);
        return request;
    }
}