package com.autoxpress.web;

import com.autoxpress.dto.CustomerRequest;
import com.autoxpress.dto.CustomerResponse;
import com.autoxpress.entity.CustomerType;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.ResourceNotFoundException;
import com.autoxpress.service.CustomerService;
import jakarta.validation.Valid;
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

import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/customers")
public class CustomerWebController {

    private final CustomerService customerService;

    public CustomerWebController(CustomerService customerService) {
        this.customerService = customerService;
    }

    // GET /customers   or   /customers?search=mukasa&type=ORGANIZATION
    @GetMapping
    public String showCustomers(@RequestParam(required = false) String search,
                                @RequestParam(required = false) CustomerType type,
                                Model model) {
        // An empty search returns every customer
        List<CustomerResponse> customers = customerService.searchCustomers(search);

        // The type filter is applied to the search result, so both can be used together
        if (type != null) {
            customers = keepOnlyType(customers, type);
        }

        model.addAttribute("customers", customers);
        model.addAttribute("search", search);
        model.addAttribute("selectedType", type);
        model.addAttribute("customerTypes", CustomerType.values());
        return "customers"; // templates/customers.html
    }

    // POST /customers   (the "Add customer" form)
    // @Valid runs the rules we wrote on CustomerRequest; the result is in bindingResult
    @PostMapping
    public String addCustomer(@Valid @ModelAttribute CustomerRequest request,
                              BindingResult bindingResult,
                              RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", FormErrors.toMessage(bindingResult));
            return "redirect:/customers";
        }

        CustomerResponse saved = customerService.createCustomer(request);
        redirectAttributes.addFlashAttribute("successMessage",
                "Customer '" + saved.getName() + "' was registered");
        return "redirect:/customers";
    }

    // POST /customers/5/update   (the "Edit customer" form)
    @PostMapping("/{id}/update")
    public String updateCustomer(@PathVariable Long id,
                                 @Valid @ModelAttribute CustomerRequest request,
                                 BindingResult bindingResult,
                                 RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", FormErrors.toMessage(bindingResult));
            return "redirect:/customers";
        }

        try {
            CustomerResponse saved = customerService.updateCustomer(id, request);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Customer '" + saved.getName() + "' was updated");
        } catch (ResourceNotFoundException | BusinessRuleException ex) {
            // The message is written by the backend, e.g. "Customer with id 9 was not found"
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/customers";
    }

    // POST /customers/5/delete   (the delete confirmation pop-up)
    @PostMapping("/{id}/delete")
    public String deleteCustomer(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            customerService.deleteCustomer(id);
            redirectAttributes.addFlashAttribute("successMessage", "Customer was deleted");
        } catch (ResourceNotFoundException | BusinessRuleException ex) {
            // e.g. "Customer cannot be deleted because they have sales records"
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/customers";
    }

    private List<CustomerResponse> keepOnlyType(List<CustomerResponse> customers, CustomerType type) {
        List<CustomerResponse> matching = new ArrayList<>();
        for (CustomerResponse customer : customers) {
            if (customer.getCustomerType() == type) {
                matching.add(customer);
            }
        }
        return matching;
    }
}