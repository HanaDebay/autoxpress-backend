package com.autoxpress.service;

import com.autoxpress.dto.ImportBatchItemRequest;
import com.autoxpress.dto.ImportBatchRequest;
import com.autoxpress.dto.ImportBatchResponse;
import com.autoxpress.entity.ImportBatch;
import com.autoxpress.entity.MovementType;
import com.autoxpress.entity.Product;
import com.autoxpress.entity.Supplier;
import com.autoxpress.exception.ResourceNotFoundException;
import com.autoxpress.repository.ImportBatchRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImportServiceTest {

    @Mock
    private ImportBatchRepository importBatchRepository;

    @Mock
    private SupplierService supplierService;

    @Mock
    private ProductService productService;

    @Mock
    private InventoryService inventoryService;

    @InjectMocks
    private ImportService importService;

    @Test
    void createImport_calculatesTotalsAndIncreasesStockForEveryItem() {
        // Arrange: one supplier and two products
        Supplier supplier = new Supplier();
        supplier.setName("Pirelli Italia");
        Product tyre = new Product();
        tyre.setName("Pirelli P7 205/55R16");
        Product pads = new Product();
        pads.setName("Brake pads");

        when(supplierService.findSupplierOrThrow(1L)).thenReturn(supplier);
        when(productService.findProductOrThrow(10L)).thenReturn(tyre);
        when(productService.findProductOrThrow(11L)).thenReturn(pads);
        // No batch exists yet this year, so the number should end in 0001
        when(importBatchRepository.countByBatchNumberStartingWith("BATCH-2026-")).thenReturn(0L);
        when(importBatchRepository.save(any(ImportBatch.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // 10 tyres at 200,000.00 and 5 pads at 50,000.50
        ImportBatchRequest request = new ImportBatchRequest();
        request.setSupplierId(1L);
        request.setCountryOfOrigin("Italy");
        request.setImportDate(LocalDate.of(2026, 12, 1));
        request.getItems().add(createItemRequest(10L, 10, "200000.00"));
        request.getItems().add(createItemRequest(11L, 5, "50000.50"));

        // Act
        ImportBatchResponse response = importService.createImport(request);

        // Assert: 2,000,000.00 + 250,002.50 = 2,250,002.50
        // compareTo is used because BigDecimal.equals also compares the scale
        assertEquals("BATCH-2026-0001", response.getBatchNumber());
        assertEquals(0, new BigDecimal("2250002.50").compareTo(response.getTotalValue()));
        assertEquals(2, response.getItems().size());

        // Stock was increased for each product, as an IMPORT movement
        verify(inventoryService).increaseStock(
                eq(tyre), eq(10), eq(MovementType.IMPORT), eq("IMPORT"), any(), anyString());
        verify(inventoryService).increaseStock(
                eq(pads), eq(5), eq(MovementType.IMPORT), eq("IMPORT"), any(), anyString());
    }

    @Test
    void createImport_whenProductDoesNotExist_savesNothingAndChangesNoStock() {
        // Arrange: the supplier exists but the product id is unknown
        when(supplierService.findSupplierOrThrow(1L)).thenReturn(new Supplier());
        when(productService.findProductOrThrow(99L))
                .thenThrow(new ResourceNotFoundException("Product", 99L));

        ImportBatchRequest request = new ImportBatchRequest();
        request.setSupplierId(1L);
        request.setCountryOfOrigin("Japan");
        request.setImportDate(LocalDate.of(2026, 12, 1));
        request.getItems().add(createItemRequest(99L, 4, "100000.00"));

        // Act + Assert
        assertThrows(ResourceNotFoundException.class, () -> importService.createImport(request));
        verify(importBatchRepository, never()).save(any(ImportBatch.class));
        verify(inventoryService, never())
                .increaseStock(any(), anyInt(), any(), any(), any(), any());
    }

    private ImportBatchItemRequest createItemRequest(Long productId, int quantity, String unitCost) {
        ImportBatchItemRequest item = new ImportBatchItemRequest();
        item.setProductId(productId);
        item.setQuantity(quantity);
        item.setUnitPurchaseCost(new BigDecimal(unitCost));
        return item;
    }
}