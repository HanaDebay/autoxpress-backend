package com.autoxpress.service;

import com.autoxpress.dto.SaleItemRequest;
import com.autoxpress.dto.SaleRequest;
import com.autoxpress.dto.SaleResponse;
import com.autoxpress.entity.Customer;
import com.autoxpress.entity.MovementType;
import com.autoxpress.entity.PaymentStatus;
import com.autoxpress.entity.Product;
import com.autoxpress.entity.Sale;
import com.autoxpress.entity.SaleItem;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.ResourceNotFoundException;
import com.autoxpress.repository.SaleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class SaleService {

    private final SaleRepository saleRepository;
    private final CustomerService customerService;
    private final ProductService productService;
    private final InventoryService inventoryService;
    private final PaymentService paymentService;

    public SaleService(SaleRepository saleRepository,
                       CustomerService customerService,
                       ProductService productService,
                       InventoryService inventoryService,
                       PaymentService paymentService) {
        this.saleRepository = saleRepository;
        this.customerService = customerService;
        this.productService = productService;
        this.inventoryService = inventoryService;
        this.paymentService = paymentService;
    }

    // ---------- Sales history ----------

    // Newest first
    public List<SaleResponse> getAllSales() {
        return toResponseList(saleRepository.findAllByOrderBySaleDateDesc());
    }

    public SaleResponse getSaleById(Long id) {
        return buildResponse(findSaleOrThrow(id));
    }

    public SaleResponse getSaleByInvoiceNumber(String invoiceNumber) {
        Sale sale = saleRepository.findByInvoiceNumber(invoiceNumber)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Sale with invoice number " + invoiceNumber + " was not found"));
        return buildResponse(sale);
    }

    public List<SaleResponse> getSalesByCustomer(Long customerId) {
        customerService.findCustomerOrThrow(customerId); // 404 if the customer does not exist
        return toResponseList(saleRepository.findByCustomerIdOrderBySaleDateDesc(customerId));
    }

    // The 5 most recent sales (dashboard)
    public List<SaleResponse> getRecentSales() {
        return toResponseList(saleRepository.findTop5ByOrderBySaleDateDesc());
    }

    // ---------- Date-range figures (used by the dashboard and reports) ----------

    // Total value of sales between two moments (start included, end excluded).
    // SUM returns null when there are no sales, so null becomes zero here.
    public BigDecimal getTotalSalesBetween(LocalDateTime start, LocalDateTime end) {
        BigDecimal total = saleRepository.sumTotalAmountBetween(start, end);
        if (total == null) {
            return BigDecimal.ZERO;
        }
        return total;
    }

    // All sales between two moments, newest first, with their payment status
    public List<SaleResponse> getSalesBetween(LocalDateTime start, LocalDateTime end) {
        return toResponseList(saleRepository
                .findBySaleDateGreaterThanEqualAndSaleDateLessThanOrderBySaleDateDesc(start, end));
    }

    // ---------- Credit: who still owes money ----------

    // Every sale that still has a balance, oldest first
    public List<SaleResponse> getSalesWithBalance() {
        return toResponseList(saleRepository.findSalesWithBalance());
    }

    // One customer's credit statement
    public List<SaleResponse> getSalesWithBalanceByCustomer(Long customerId) {
        customerService.findCustomerOrThrow(customerId);
        return toResponseList(saleRepository.findSalesWithBalanceByCustomerId(customerId));
    }

    // Sales filtered by UNPAID, PARTIALLY_PAID or FULLY_PAID.
    // The status is calculated per sale, so we load the sales and keep the matching ones.
    // This is simple and fine for a shop of this size; see "Limits" below.
    public List<SaleResponse> getSalesByPaymentStatus(PaymentStatus status) {
        List<SaleResponse> matching = new ArrayList<>();
        for (Sale sale : saleRepository.findAllByOrderBySaleDateDesc()) {
            SaleResponse response = buildResponse(sale);
            if (response.getPaymentStatus() == status) {
                matching.add(response);
            }
        }
        return matching;
    }

    // ---------- Registering a sale ----------

    // ONE transaction: if any product is missing, stock is insufficient, or the
    // initial payment is invalid, nothing is saved and no stock changes.
    @Transactional
    public SaleResponse createSale(SaleRequest request) {
        // Fail early on a request that is inconsistent
        if (request.getInitialPaymentAmount() != null
                && request.getInitialPaymentMethod() == null) {
            throw new BusinessRuleException(
                    "Payment method is required when an initial payment amount is given");
        }

        Customer customer = customerService.findCustomerOrThrow(request.getCustomerId());

        Sale sale = new Sale();
        sale.setInvoiceNumber(generateInvoiceNumber());
        sale.setCustomer(customer);

        // Build every line and add up the sale total
        BigDecimal saleTotal = BigDecimal.ZERO;
        for (SaleItemRequest itemRequest : request.getItems()) {
            Product product = productService.findProductOrThrow(itemRequest.getProductId());

            SaleItem item = new SaleItem();
            item.setProduct(product);
            item.setQuantity(itemRequest.getQuantity());

            // Price snapshot: copy the CURRENT selling price into the item.
            // If the product price changes next month, this invoice stays the same.
            item.setUnitPrice(product.getSellingPrice());

            // line total = unit price x quantity
            BigDecimal lineTotal = product.getSellingPrice()
                    .multiply(BigDecimal.valueOf(itemRequest.getQuantity()));
            item.setLineTotal(lineTotal);

            sale.addItem(item);
            saleTotal = saleTotal.add(lineTotal);
        }
        sale.setTotalAmount(saleTotal);

        // Save first so the sale has an id for the stock movement records
        Sale savedSale = saleRepository.save(sale);

        // Take the sold products out of stock. InventoryService throws
        // InsufficientStockException if any product does not have enough,
        // which rolls back the whole sale.
        for (SaleItem item : savedSale.getItems()) {
            inventoryService.decreaseStock(
                    item.getProduct(),
                    item.getQuantity(),
                    MovementType.SALE,
                    "SALE",
                    savedSale.getId(),
                    "Sale " + savedSale.getInvoiceNumber());
        }

        // Money received now (cash sale or deposit). Without it the sale is fully deferred.
        if (request.getInitialPaymentAmount() != null) {
            paymentService.addPayment(
                    savedSale,
                    request.getInitialPaymentAmount(),
                    request.getInitialPaymentMethod(),
                    request.getInitialPaymentReference());
        }

        return buildResponse(savedSale);
    }

    // Public so other services can reuse the "find or 404" logic
    public Sale findSaleOrThrow(Long id) {
        return saleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sale", id));
    }

    // Builds numbers like INV-20261204-0001: today's date, then a running count for that day.
    // The unique constraint on invoiceNumber is the safety net if two sales
    // are registered at the same instant.
    private String generateInvoiceNumber() {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String prefix = "INV-" + datePart + "-";
        long salesToday = saleRepository.countByInvoiceNumberStartingWith(prefix);
        return prefix + String.format("%04d", salesToday + 1);
    }

    // Adds the calculated payment information to a sale
    private SaleResponse buildResponse(Sale sale) {
        BigDecimal amountPaid = paymentService.getAmountPaid(sale.getId());
        BigDecimal balance = sale.getTotalAmount().subtract(amountPaid);
        PaymentStatus status = PaymentStatus.calculate(sale.getTotalAmount(), amountPaid);
        return new SaleResponse(sale, amountPaid, balance, status);
    }

    private List<SaleResponse> toResponseList(List<Sale> sales) {
        List<SaleResponse> responses = new ArrayList<>();
        for (Sale sale : sales) {
            responses.add(buildResponse(sale));
        }
        return responses;
    }
}