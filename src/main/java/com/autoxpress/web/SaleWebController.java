package com.autoxpress.web;

import com.autoxpress.dto.CustomerResponse;
import com.autoxpress.dto.SaleRequest;
import com.autoxpress.dto.SaleResponse;
import com.autoxpress.entity.PaymentMethod;
import com.autoxpress.entity.PaymentStatus;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.InsufficientStockException;
import com.autoxpress.exception.ResourceNotFoundException;
import com.autoxpress.service.CustomerService;
import com.autoxpress.service.PaymentService;
import com.autoxpress.service.ProductService;
import com.autoxpress.service.SaleService;
import jakarta.validation.Valid;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

// Sales can be registered and viewed, but never edited or deleted
@Controller
@RequestMapping("/sales")
public class SaleWebController {

    private final SaleService saleService;
    private final CustomerService customerService;
    private final ProductService productService;
    private final PaymentService paymentService;

    public SaleWebController(SaleService saleService,
                             CustomerService customerService,
                             ProductService productService,
                             PaymentService paymentService) {
        this.saleService = saleService;
        this.customerService = customerService;
        this.productService = productService;
        this.paymentService = paymentService;
    }

    // GET /sales   or   /sales?invoice=1203&customerId=1&status=UNPAID
    @GetMapping
    public String showSales(@RequestParam(required = false) String invoice,
                            @RequestParam(required = false) Long customerId,
                            @RequestParam(required = false) PaymentStatus status,
                            Model model) {
        // Start from all sales, or from one customer's sales
        List<SaleResponse> sales = new ArrayList<>();
        try {
            if (customerId != null) {
                sales = saleService.getSalesByCustomer(customerId);
            } else {
                sales = saleService.getAllSales();
            }
        } catch (ResourceNotFoundException ex) {
            // An unknown customer id in the address bar
            model.addAttribute("errorMessage", ex.getMessage());
        }

        // Keep the sales that match the invoice text and the payment status,
        // and add up the totals of what is shown
        String invoiceText = "";
        if (invoice != null) {
            invoiceText = invoice.trim().toUpperCase();
        }

        List<SaleResponse> shownSales = new ArrayList<>();
        BigDecimal totalValue = BigDecimal.ZERO;
        BigDecimal totalBalance = BigDecimal.ZERO;
        for (SaleResponse sale : sales) {
            boolean statusMatches = (status == null || sale.getPaymentStatus() == status);
            boolean invoiceMatches = invoiceText.isEmpty()
                    || sale.getInvoiceNumber().toUpperCase().contains(invoiceText);
            if (statusMatches && invoiceMatches) {
                shownSales.add(sale);
                totalValue = totalValue.add(sale.getTotalAmount());
                totalBalance = totalBalance.add(sale.getBalance());
            }
        }

        model.addAttribute("sales", shownSales);
        model.addAttribute("totalValue", totalValue);
        model.addAttribute("totalBalance", totalBalance);
        model.addAttribute("invoice", invoice);
        model.addAttribute("selectedCustomerId", customerId);
        model.addAttribute("selectedStatus", status);
        // For the filter and for the "New sale" form
        model.addAttribute("customers", customerService.getAllCustomers());
        model.addAttribute("products", productService.getAllProducts());
        model.addAttribute("paymentStatuses", PaymentStatus.values());
        model.addAttribute("paymentMethods", PaymentMethod.values());
        return "sales"; // templates/sales.html
    }

    // POST /sales   (the "New sale" form)
    // Spring builds request.getItems() from the fields items[0].productId, items[0].quantity, ...
    @PostMapping
    public String registerSale(@Valid @ModelAttribute SaleRequest request,
                               BindingResult bindingResult,
                               RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", FormErrors.toMessage(bindingResult));
            return "redirect:/sales";
        }

        try {
            // One transaction: saves the sale, deducts the stock and (optionally) records the first payment.
            // If anything fails, none of it is kept.
            SaleResponse saved = saleService.createSale(request);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Sale " + saved.getInvoiceNumber() + " was registered");
            // Go straight to the invoice of the new sale
            return "redirect:/sales/" + saved.getId();
        } catch (ResourceNotFoundException | BusinessRuleException | InsufficientStockException ex) {
            // e.g. "Insufficient stock for 'Oil filter (Toyota)': available 3, requested 5"
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (ConcurrencyFailureException | DataIntegrityViolationException ex) {
            // Another sale or stock change happened at the very same moment
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Another change happened at the same moment. Nothing was saved, please try again.");
        }
        return "redirect:/sales";
    }

    // GET /sales/8   (the invoice page, which can be printed)
    @GetMapping("/{id}")
    public String showInvoice(@PathVariable Long id,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        try {
            SaleResponse sale = saleService.getSaleById(id);
            // The invoice also shows the customer's phone and address
            CustomerResponse customer = customerService.getCustomerById(sale.getCustomerId());

            model.addAttribute("sale", sale);
            model.addAttribute("customer", customer);
            model.addAttribute("payments", paymentService.getPaymentsBySale(id));
            return "sale-invoice"; // templates/sale-invoice.html
        } catch (ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/sales";
        }
    }
}
