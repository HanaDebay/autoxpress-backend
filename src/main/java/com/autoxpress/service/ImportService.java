package com.autoxpress.service;

import com.autoxpress.dto.ImportBatchItemRequest;
import com.autoxpress.dto.ImportBatchRequest;
import com.autoxpress.dto.ImportBatchResponse;
import com.autoxpress.entity.ImportBatch;
import com.autoxpress.entity.ImportBatchItem;
import com.autoxpress.entity.MovementType;
import com.autoxpress.entity.Product;
import com.autoxpress.entity.Supplier;
import com.autoxpress.exception.ResourceNotFoundException;
import com.autoxpress.repository.ImportBatchRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ImportService {

    private final ImportBatchRepository importBatchRepository;
    private final SupplierService supplierService;
    private final ProductService productService;
    private final InventoryService inventoryService;

    public ImportService(ImportBatchRepository importBatchRepository,
                         SupplierService supplierService,
                         ProductService productService,
                         InventoryService inventoryService) {
        this.importBatchRepository = importBatchRepository;
        this.supplierService = supplierService;
        this.productService = productService;
        this.inventoryService = inventoryService;
    }

    // Newest imports.html first
    public List<ImportBatchResponse> getAllImports() {
        return toResponseList(importBatchRepository.findAllByOrderByImportDateDesc());
    }

    public List<ImportBatchResponse> getImportsBySupplier(Long supplierId) {
        supplierService.findSupplierOrThrow(supplierId); // 404 if the supplier does not exist
        return toResponseList(
                importBatchRepository.findBySupplierIdOrderByImportDateDesc(supplierId));
    }

    public ImportBatchResponse getImportById(Long id) {
        ImportBatch batch = importBatchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Import batch", id));
        return new ImportBatchResponse(batch);
    }

    // Registers an import batch and adds the received products to stock.
    // Everything below is ONE transaction: if any product does not exist, or anything
    // else fails, no batch is saved and no stock changes.
    @Transactional
    public ImportBatchResponse createImport(ImportBatchRequest request) {
        Supplier supplier = supplierService.findSupplierOrThrow(request.getSupplierId());

        ImportBatch batch = new ImportBatch();
        batch.setBatchNumber(generateBatchNumber(request.getImportDate()));
        batch.setSupplier(supplier);
        batch.setCountryOfOrigin(request.getCountryOfOrigin().trim());
        batch.setImportDate(request.getImportDate());
        batch.setNotes(request.getNotes());

        // Build every item and add up the batch total
        BigDecimal batchTotal = BigDecimal.ZERO;
        for (ImportBatchItemRequest itemRequest : request.getItems()) {
            Product product = productService.findProductOrThrow(itemRequest.getProductId());

            ImportBatchItem item = new ImportBatchItem();
            item.setProduct(product);
            item.setQuantity(itemRequest.getQuantity());
            // The purchase cost is stored on the item, NOT on the product,
            // so each batch keeps its own historical cost
            item.setUnitPurchaseCost(itemRequest.getUnitPurchaseCost());
            item.setUnitSellingPrice(itemRequest.getUnitSellingPrice());

            // line total = unit cost x quantity
            BigDecimal lineTotal = itemRequest.getUnitPurchaseCost()
                    .multiply(BigDecimal.valueOf(itemRequest.getQuantity()));
            item.setLineTotal(lineTotal);

            batch.addItem(item);
            batchTotal = batchTotal.add(lineTotal);
        }
        batch.setTotalValue(batchTotal);

        // Save the batch first so it has an id to put in the stock movement records
        ImportBatch savedBatch = importBatchRepository.save(batch);

        // Now increase the stock of every product in the batch
        for (ImportBatchItem item : savedBatch.getItems()) {
            inventoryService.increaseStock(
                    item.getProduct(),
                    item.getQuantity(),
                    MovementType.IMPORT,
                    "IMPORT",
                    savedBatch.getId(),
                    "Import batch " + savedBatch.getBatchNumber());
        }

        return new ImportBatchResponse(savedBatch);
    }

    // Builds numbers like BATCH-2026-0001: prefix with the year, then a running count.
    // The unique constraint on batchNumber is the safety net if two imports.html are
    // registered at the same instant.
    private String generateBatchNumber(LocalDate importDate) {
        String prefix = "BATCH-" + importDate.getYear() + "-";
        long existingCount = importBatchRepository.countByBatchNumberStartingWith(prefix);
        return prefix + String.format("%04d", existingCount + 1);
    }

    private List<ImportBatchResponse> toResponseList(List<ImportBatch> batches) {
        List<ImportBatchResponse> responses = new ArrayList<>();
        for (ImportBatch batch : batches) {
            responses.add(new ImportBatchResponse(batch));
        }
        return responses;
    }
}