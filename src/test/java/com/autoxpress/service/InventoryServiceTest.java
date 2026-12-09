package com.autoxpress.service;

import com.autoxpress.dto.StockAdjustmentRequest;
import com.autoxpress.entity.MovementType;
import com.autoxpress.entity.Product;
import com.autoxpress.entity.StockMovement;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.InsufficientStockException;
import com.autoxpress.repository.ProductRepository;
import com.autoxpress.repository.StockMovementRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private StockMovementRepository stockMovementRepository;

    @Mock
    private ProductService productService;

    @InjectMocks
    private InventoryService inventoryService;

    @Test
    void increaseStock_addsQuantityAndRecordsMovement() {
        // Arrange: a product with 10 units
        Product product = createProduct("Michelin 205/55R16", 10);
        // The fake movement repository returns what it was given
        when(stockMovementRepository.save(any(StockMovement.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act: receive 5 more units from import batch 7
        StockMovement movement = inventoryService.increaseStock(
                product, 5, MovementType.IMPORT, "IMPORT", 7L, "Import batch BATCH-2026-0001");

        // Assert: stock went up and the movement describes why
        assertEquals(15, product.getQuantityInStock());
        assertEquals(MovementType.IMPORT, movement.getMovementType());
        assertEquals(5, movement.getQuantity());
        assertEquals(7L, movement.getReferenceId());
    }

    @Test
    void decreaseStock_whenNotEnoughStock_throwsAndLeavesStockUnchanged() {
        // Arrange: only 3 units available
        Product product = createProduct("Brake pads", 3);

        // Act + Assert: asking for 10 must fail
        assertThrows(InsufficientStockException.class, () ->
                inventoryService.decreaseStock(
                        product, 10, MovementType.SALE, "SALE", 1L, "Sale INV-1"));

        // Stock is untouched and no movement was recorded
        assertEquals(3, product.getQuantityInStock());
        verify(stockMovementRepository, never()).save(any(StockMovement.class));
    }

    @Test
    void recordAdjustment_withSaleType_isRejected() {
        // Arrange: staff try to create a SALE movement by hand
        StockAdjustmentRequest request = new StockAdjustmentRequest();
        request.setProductId(1L);
        request.setAdjustmentType(MovementType.SALE);
        request.setQuantity(2);
        request.setDescription("Trying to cheat");

        // Act + Assert
        assertThrows(BusinessRuleException.class,
                () -> inventoryService.recordAdjustment(request));
    }

    @Test
    void getTotalUnitsInStock_whenThereAreNoProducts_returnsZero() {
        // SUM returns null on an empty table; the service must turn that into 0
        when(productRepository.sumTotalStock()).thenReturn(null);

        assertEquals(0L, inventoryService.getTotalUnitsInStock());
    }

    private Product createProduct(String name, int quantity) {
        Product product = new Product();
        product.setName(name);
        product.setQuantityInStock(quantity);
        return product;
    }
}