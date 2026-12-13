package com.autoxpress.web;

import com.autoxpress.dto.ImportBatchRequest;
import com.autoxpress.dto.ImportBatchResponse;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.ResourceNotFoundException;
import com.autoxpress.service.ImportService;
import com.autoxpress.service.ProductService;
import com.autoxpress.service.SupplierService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// Imports can be registered and viewed, but never edited or deleted
@Controller
@RequestMapping("/imports")
public class ImportWebController {

    private final ImportService importService;
    private final SupplierService supplierService;
    private final ProductService productService;

    public ImportWebController(ImportService importService,
                               SupplierService supplierService,
                               ProductService productService) {
        this.importService = importService;
        this.supplierService = supplierService;
        this.productService = productService;
    }

    // GET /imports
    @GetMapping
    public String showImports(Model model) {
        model.addAttribute("imports", importService.getAllImports());
        // The form needs suppliers and products for its dropdowns
        model.addAttribute("suppliers", supplierService.getAllSuppliers());
        model.addAttribute("products", productService.getAllProducts());
        return "imports"; // templates/imports.html
    }

    // POST /imports   (the "New import" form)
    // Spring builds request.getItems() from the fields items[0].productId, items[1].productId, ...
    @PostMapping
    public String registerImport(@Valid @ModelAttribute ImportBatchRequest request,
                                 BindingResult bindingResult,
                                 RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", FormErrors.toMessage(bindingResult));
            return "redirect:/imports";
        }

        try {
            // One transaction: saves the batch AND increases the stock of every product
            ImportBatchResponse saved = importService.createImport(request);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Import " + saved.getBatchNumber() + " was registered and the stock was updated");
        } catch (ResourceNotFoundException | BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/imports";
    }
}