package com.autoxpress.web;

import com.autoxpress.dto.SupplierRequest;
import com.autoxpress.dto.SupplierResponse;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.ResourceNotFoundException;
import com.autoxpress.service.SupplierService;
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

import java.util.List;

@Controller
@RequestMapping("/suppliers")
public class SupplierWebController {

    private final SupplierService supplierService;

    public SupplierWebController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    // GET /suppliers   or   /suppliers?search=italy
    @GetMapping
    public String showSuppliers(@RequestParam(required = false) String search, Model model) {
        List<SupplierResponse> suppliers = supplierService.searchSuppliers(search);

        model.addAttribute("suppliers", suppliers);
        model.addAttribute("search", search);
        return "suppliers"; // templates/suppliers.html
    }

    @PostMapping
    public String addSupplier(@Valid @ModelAttribute SupplierRequest request,
                              BindingResult bindingResult,
                              RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", FormErrors.toMessage(bindingResult));
            return "redirect:/suppliers";
        }

        SupplierResponse saved = supplierService.createSupplier(request);
        redirectAttributes.addFlashAttribute("successMessage",
                "Supplier '" + saved.getName() + "' was registered");
        return "redirect:/suppliers";
    }

    @PostMapping("/{id}/update")
    public String updateSupplier(@PathVariable Long id,
                                 @Valid @ModelAttribute SupplierRequest request,
                                 BindingResult bindingResult,
                                 RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", FormErrors.toMessage(bindingResult));
            return "redirect:/suppliers";
        }

        try {
            SupplierResponse saved = supplierService.updateSupplier(id, request);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Supplier '" + saved.getName() + "' was updated");
        } catch (ResourceNotFoundException | BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/suppliers";
    }

    @PostMapping("/{id}/delete")
    public String deleteSupplier(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            supplierService.deleteSupplier(id);
            redirectAttributes.addFlashAttribute("successMessage", "Supplier was deleted");
        } catch (ResourceNotFoundException | BusinessRuleException ex) {
            // e.g. "Supplier cannot be deleted because they have import batch records"
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/suppliers";
    }
}