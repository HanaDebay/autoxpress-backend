package com.autoxpress.web;

import com.autoxpress.dto.ProductResponse;
import com.autoxpress.dto.StockAdjustmentRequest;
import com.autoxpress.dto.StockMovementResponse;
import com.autoxpress.entity.MovementType;
import com.autoxpress.entity.ProductCategory;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.InsufficientStockException;
import com.autoxpress.exception.ResourceNotFoundException;
import com.autoxpress.service.InventoryService;
import com.autoxpress.service.ProductService;
import com.autoxpress.service.ReportService;
import jakarta.validation.Valid;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/inventory")
public class InventoryWebController {

    // The movement history shows at most this many rows (newest first)
    private static final int MAX_MOVEMENT_ROWS = 200;

    private final InventoryService inventoryService;
    private final ProductService productService;
    private final ReportService reportService;

    public InventoryWebController(InventoryService inventoryService,
                                  ProductService productService,
                                  ReportService reportService) {
        this.inventoryService = inventoryService;
        this.productService = productService;
        this.reportService = reportService;
    }

    // GET /inventory   or   /inventory?search=bosch&category=SPARE_PART&lowOnly=true
    @GetMapping
    public String showStock(@RequestParam(required = false) String search,
                            @RequestParam(required = false) ProductCategory category,
                            @RequestParam(defaultValue = "false") boolean lowOnly,
                            Model model) {
        // An empty search returns every product
        List<ProductResponse> products = productService.searchProducts(search);

        // Keep only the products that match the category and the low-stock filter
        List<ProductResponse> shownProducts = new ArrayList<>();
        for (ProductResponse product : products) {
            boolean categoryMatches = (category == null || product.getCategory() == category);
            boolean stockMatches = (!lowOnly || product.isLowStock());
            if (categoryMatches && stockMatches) {
                shownProducts.add(product);
            }
        }

        model.addAttribute("products", shownProducts);
        // The summary cards use the same figures as /api/reports/inventory
        model.addAttribute("summary", reportService.getInventoryReport());
        model.addAttribute("search", search);
        model.addAttribute("selectedCategory", category);
        model.addAttribute("lowOnly", lowOnly);
        model.addAttribute("categories", ProductCategory.values());
        return "inventory"; // templates/inventory.html
    }

    // POST /inventory/adjustments   (the "Adjust stock" pop-up)
    @PostMapping("/adjustments")
    public String adjustStock(@Valid @ModelAttribute StockAdjustmentRequest request,
                              BindingResult bindingResult,
                              RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", FormErrors.toMessage(bindingResult));
            return "redirect:/inventory";
        }

        try {
            // Changes the stock AND writes the stock movement, in one transaction
            StockMovementResponse movement = inventoryService.recordAdjustment(request);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Stock was adjusted for '" + movement.getProductName() + "'");
        } catch (ResourceNotFoundException | BusinessRuleException | InsufficientStockException ex) {
            // e.g. "Insufficient stock for 'Oil filter (Toyota)': available 1, requested 5"
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (ConcurrencyFailureException ex) {
            // Two people changed the same product at the same moment
            redirectAttributes.addFlashAttribute("errorMessage",
                    "This product was changed by another user at the same time. Please try again.");
        }
        return "redirect:/inventory";
    }

    // GET /inventory/movements   or   /inventory/movements?productId=6&type=SALE
    @GetMapping("/movements")
    public String showMovements(@RequestParam(required = false) Long productId,
                                @RequestParam(required = false) MovementType type,
                                Model model) {
        List<StockMovementResponse> movements = new ArrayList<>();
        try {
            if (productId != null) {
                // The service throws "not found" for an unknown product id
                movements = keepOnlyType(inventoryService.getMovementsByProduct(productId), type);
            } else if (type != null) {
                movements = inventoryService.getMovementsByType(type);
            } else {
                movements = inventoryService.getAllMovements();
            }
        } catch (ResourceNotFoundException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
        }

        // The list is already newest first; show only the latest rows
        boolean truncated = movements.size() > MAX_MOVEMENT_ROWS;
        if (truncated) {
            movements = movements.subList(0, MAX_MOVEMENT_ROWS);
        }

        model.addAttribute("movements", movements);
        model.addAttribute("truncated", truncated);
        model.addAttribute("maxRows", MAX_MOVEMENT_ROWS);
        // The filter dropdowns
        model.addAttribute("products", productService.getAllProducts());
        model.addAttribute("movementTypes", MovementType.values());
        model.addAttribute("selectedProductId", productId);
        model.addAttribute("selectedType", type);
        return "inventory-movements"; // templates/inventory-movements.html
    }

    // Keeps only the movements of one type; no type means keep everything
    private List<StockMovementResponse> keepOnlyType(List<StockMovementResponse> movements,
                                                     MovementType type) {
        if (type == null) {
            return movements;
        }
        List<StockMovementResponse> matching = new ArrayList<>();
        for (StockMovementResponse movement : movements) {
            if (movement.getMovementType() == type) {
                matching.add(movement);
            }
        }
        return matching;
    }
}