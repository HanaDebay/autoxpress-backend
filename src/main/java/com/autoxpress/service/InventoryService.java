package com.autoxpress.service;

import com.autoxpress.dto.ProductResponse;
import com.autoxpress.dto.StockAdjustmentRequest;
import com.autoxpress.dto.StockMovementResponse;
import com.autoxpress.entity.MovementType;
import com.autoxpress.entity.Product;
import com.autoxpress.entity.StockMovement;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.InsufficientStockException;
import com.autoxpress.repository.ProductRepository;
import com.autoxpress.repository.StockMovementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

// The ONLY class allowed to change Product.quantityInStock.
// Every change is written together with a StockMovement record.
@Service
@Transactional(readOnly = true)
public class InventoryService {

    private final ProductRepository productRepository;
    private final StockMovementRepository stockMovementRepository;
    private final ProductService productService;

    public InventoryService(ProductRepository productRepository,
                            StockMovementRepository stockMovementRepository,
                            ProductService productService) {
        this.productRepository = productRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.productService = productService;
    }

    // ---------- Reading stock ----------

    // Available stock for every product
    public List<ProductResponse> getStockLevels() {
        return productService.getAllProducts();
    }

    // Products at or below their reorder level
    public List<ProductResponse> getLowStockProducts() {
        List<Product> products = productRepository.findLowStockProducts();
        List<ProductResponse> responses = new ArrayList<>();
        for (Product product : products) {
            responses.add(new ProductResponse(product));
        }
        return responses;
    }

    // Total number of units in the shop
    public long getTotalUnitsInStock() {
        Long total = productRepository.sumTotalStock();
        // SUM returns null when there are no products at all
        if (total == null) {
            return 0;
        }
        return total;
    }

    // ---------- Movement history ----------

    public List<StockMovementResponse> getAllMovements() {
        return toResponseList(stockMovementRepository.findAllByOrderByMovementDateDesc());
    }

    public List<StockMovementResponse> getMovementsByProduct(Long productId) {
        // Throws 404 if the product does not exist, instead of returning an empty list
        productService.findProductOrThrow(productId);
        return toResponseList(
                stockMovementRepository.findByProductIdOrderByMovementDateDesc(productId));
    }

    // Use IMPORT to see "stock received" and SALE to see "stock sold"
    public List<StockMovementResponse> getMovementsByType(MovementType movementType) {
        return toResponseList(
                stockMovementRepository.findByMovementTypeOrderByMovementDateDesc(movementType));
    }

    // ---------- Changing stock ----------

    // A manual correction entered by staff
    @Transactional
    public StockMovementResponse recordAdjustment(StockAdjustmentRequest request) {
        // Only the two adjustment types are allowed here. IMPORT and SALE
        // movements are created by ImportService and SaleService, never by hand.
        MovementType type = request.getAdjustmentType();
        if (type != MovementType.ADJUSTMENT_IN && type != MovementType.ADJUSTMENT_OUT) {
            throw new BusinessRuleException(
                    "Adjustment type must be ADJUSTMENT_IN or ADJUSTMENT_OUT");
        }

        Product product = productService.findProductOrThrow(request.getProductId());

        StockMovement movement;
        if (type == MovementType.ADJUSTMENT_IN) {
            movement = increaseStock(product, request.getQuantity(), type,
                    "ADJUSTMENT", null, request.getDescription());
        } else {
            movement = decreaseStock(product, request.getQuantity(), type,
                    "ADJUSTMENT", null, request.getDescription());
        }
        return new StockMovementResponse(movement);
    }

    // Adds stock and records the movement. Used by imports.html and positive adjustments.
    // @Transactional joins the caller's transaction, so the stock change and the
    // business record (e.g. the import batch) are saved or rolled back together.
    @Transactional
    public StockMovement increaseStock(Product product, int quantity, MovementType movementType,
                                       String referenceType, Long referenceId, String description) {
        checkQuantityIsPositive(quantity);

        product.setQuantityInStock(product.getQuantityInStock() + quantity);
        productRepository.save(product);

        return saveMovement(product, movementType, quantity, referenceType, referenceId, description);
    }

    // Removes stock and records the movement. Used by sales and negative adjustments.
    // Stock can never become negative.
    @Transactional
    public StockMovement decreaseStock(Product product, int quantity, MovementType movementType,
                                       String referenceType, Long referenceId, String description) {
        checkQuantityIsPositive(quantity);

        int available = product.getQuantityInStock();
        if (available < quantity) {
            throw new InsufficientStockException(product.getName(), available, quantity);
        }

        product.setQuantityInStock(available - quantity);
        productRepository.save(product);

        return saveMovement(product, movementType, quantity, referenceType, referenceId, description);
    }

    private void checkQuantityIsPositive(int quantity) {
        if (quantity <= 0) {
            throw new BusinessRuleException("Quantity must be greater than zero");
        }
    }

    // Quantity is always stored as a positive number; movementType gives the direction
    private StockMovement saveMovement(Product product, MovementType movementType, int quantity,
                                       String referenceType, Long referenceId, String description) {
        StockMovement movement = new StockMovement();
        movement.setProduct(product);
        movement.setMovementType(movementType);
        movement.setQuantity(quantity);
        movement.setReferenceType(referenceType);
        movement.setReferenceId(referenceId);
        movement.setDescription(description);
        return stockMovementRepository.save(movement);
    }

    private List<StockMovementResponse> toResponseList(List<StockMovement> movements) {
        List<StockMovementResponse> responses = new ArrayList<>();
        for (StockMovement movement : movements) {
            responses.add(new StockMovementResponse(movement));
        }
        return responses;
    }
}