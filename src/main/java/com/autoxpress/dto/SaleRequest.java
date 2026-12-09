package com.autoxpress.dto;

import com.autoxpress.entity.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class SaleRequest {

    @NotNull(message = "Customer id is required")
    private Long customerId;

    @NotEmpty(message = "A sale must contain at least one item")
    @Valid
    private List<SaleItemRequest> items = new ArrayList<>();

    // ---- Optional: money received at the time of sale ----
    // Leave all three out for a fully deferred (credit) sale.

    @Positive(message = "Initial payment must be greater than zero")
    @Digits(integer = 13, fraction = 2, message = "Initial payment can have at most 2 decimal places")
    private BigDecimal initialPaymentAmount;

    private PaymentMethod initialPaymentMethod;

    @Size(max = 50, message = "Payment reference must not exceed 50 characters")
    private String initialPaymentReference;

    public SaleRequest() { }

    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
    public List<SaleItemRequest> getItems() { return items; }
    public void setItems(List<SaleItemRequest> items) { this.items = items; }
    public BigDecimal getInitialPaymentAmount() { return initialPaymentAmount; }
    public void setInitialPaymentAmount(BigDecimal initialPaymentAmount) { this.initialPaymentAmount = initialPaymentAmount; }
    public PaymentMethod getInitialPaymentMethod() { return initialPaymentMethod; }
    public void setInitialPaymentMethod(PaymentMethod initialPaymentMethod) { this.initialPaymentMethod = initialPaymentMethod; }
    public String getInitialPaymentReference() { return initialPaymentReference; }
    public void setInitialPaymentReference(String initialPaymentReference) { this.initialPaymentReference = initialPaymentReference; }
}