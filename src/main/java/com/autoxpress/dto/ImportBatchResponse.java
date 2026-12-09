package com.autoxpress.dto;

import com.autoxpress.entity.ImportBatch;
import com.autoxpress.entity.ImportBatchItem;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ImportBatchResponse {

    private final Long id;
    private final String batchNumber;
    private final Long supplierId;
    private final String supplierName;
    private final String countryOfOrigin;
    private final LocalDate importDate;
    private final BigDecimal totalValue;
    private final String notes;
    private final List<ImportBatchItemResponse> items = new ArrayList<>();

    public ImportBatchResponse(ImportBatch batch) {
        this.id = batch.getId();
        this.batchNumber = batch.getBatchNumber();
        this.supplierId = batch.getSupplier().getId();
        this.supplierName = batch.getSupplier().getName();
        this.countryOfOrigin = batch.getCountryOfOrigin();
        this.importDate = batch.getImportDate();
        this.totalValue = batch.getTotalValue();
        this.notes = batch.getNotes();
        for (ImportBatchItem item : batch.getItems()) {
            this.items.add(new ImportBatchItemResponse(item));
        }
    }

    public Long getId() { return id; }
    public String getBatchNumber() { return batchNumber; }
    public Long getSupplierId() { return supplierId; }
    public String getSupplierName() { return supplierName; }
    public String getCountryOfOrigin() { return countryOfOrigin; }
    public LocalDate getImportDate() { return importDate; }
    public BigDecimal getTotalValue() { return totalValue; }
    public String getNotes() { return notes; }
    public List<ImportBatchItemResponse> getItems() { return items; }
}