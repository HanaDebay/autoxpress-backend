package com.autoxpress.web;

import com.autoxpress.dto.ProductRequest;
import com.autoxpress.dto.ProductResponse;
import com.autoxpress.entity.ProductCategory;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.ResourceNotFoundException;
import com.autoxpress.service.ProductService;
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
@RequestMapping("/products")
public class ProductWebController {

    private final ProductService productService;

    public ProductWebController(ProductService productService) {
        this.productService = productService;
    }

    // GET /products   or   /products?search=bosch&category=SPARE_PART
    @GetMapping
    public String showProducts(@RequestParam(required = false) String search,
                               @RequestParam(required = false) ProductCategory category,
                               Model model) {
        // An empty search returns every product
        List<ProductResponse> products = productService.searchProducts(search);

        // The category filter is applied to the search result, so both can be used together
        if (category != null) {
            products = keepOnlyCategory(products, category);
        }

        model.addAttribute("products", products);
        model.addAttribute("search", search);
        model.addAttribute("selectedCategory", category);
        model.addAttribute("categories", ProductCategory.values());
        return "products"; // templates/products.html
    }

    // POST /products   (the "Add product" form)
    // A new product always starts with zero stock; stock arrives through an import
    @PostMapping
    public String addProduct(@Valid @ModelAttribute ProductRequest request,
                             BindingResult bindingResult,
                             RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", FormErrors.toMessage(bindingResult));
            return "redirect:/products";
        }

        ProductResponse saved = productService.createProduct(request);
        redirectAttributes.addFlashAttribute("successMessage",
                "Product '" + saved.getName() + "' was registered");
        return "redirect:/products";
    }

    // POST /products/5/update   (the "Edit product" form; it cannot change stock)
    @PostMapping("/{id}/update")
    public String updateProduct(@PathVariable Long id,
                                @Valid @ModelAttribute ProductRequest request,
                                BindingResult bindingResult,
                                RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", FormErrors.toMessage(bindingResult));
            return "redirect:/products";
        }

        try {
            ProductResponse saved = productService.updateProduct(id, request);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Product '" + saved.getName() + "' was updated");
        } catch (ResourceNotFoundException | BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/products";
    }

    // POST /products/5/delete
    @PostMapping("/{id}/delete")
    public String deleteProduct(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            productService.deleteProduct(id);
            redirectAttributes.addFlashAttribute("successMessage", "Product was deleted");
        } catch (ResourceNotFoundException | BusinessRuleException ex) {
            // e.g. "Product cannot be deleted because it has stock history"
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/products";
    }

    private List<ProductResponse> keepOnlyCategory(List<ProductResponse> products,
                                                   ProductCategory category) {
        List<ProductResponse> matching = new ArrayList<>();
        for (ProductResponse product : products) {
            if (product.getCategory() == category) {
                matching.add(product);
            }
        }
        return matching;
    }
}