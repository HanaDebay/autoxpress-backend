package com.autoxpress.controller;

import com.autoxpress.dto.ProductResponse;
import com.autoxpress.dto.StockAdjustmentRequest;
import com.autoxpress.dto.StockMovementResponse;
import com.autoxpress.entity.MovementType;
import com.autoxpress.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    // GET /api/inventory/stock       available stock of every product
    @GetMapping("/stock")
    public List<ProductResponse> getStockLevels() {
        return inventoryService.getStockLevels();
    }

    // GET /api/inventory/low-stock   products at or below their reorder level
    @GetMapping("/low-stock")
    public List<ProductResponse> getLowStockProducts() {
        return inventoryService.getLowStockProducts();
    }

    // GET /api/inventory/movements                   full history, newest first
    // GET /api/inventory/movements?productId=1       history of one product (used first)
    // GET /api/inventory/movements?type=IMPORT       stock received
    // GET /api/inventory/movements?type=SALE         stock sold
    @GetMapping("/movements")
    public List<StockMovementResponse> getMovements(@RequestParam(required = false) Long productId,
                                                    @RequestParam(required = false) MovementType type) {
        if (productId != null) {
            return inventoryService.getMovementsByProduct(productId);
        }
        if (type != null) {
            return inventoryService.getMovementsByType(type);
        }
        return inventoryService.getAllMovements();
    }

    // POST /api/inventory/adjustments   manual correction with a mandatory reason
    @PostMapping("/adjustments")
    @ResponseStatus(HttpStatus.CREATED)
    public StockMovementResponse recordAdjustment(@Valid @RequestBody StockAdjustmentRequest request) {
        return inventoryService.recordAdjustment(request);
    }
}