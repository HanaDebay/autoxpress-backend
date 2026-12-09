package com.autoxpress.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Data the client sends to register an import batch.
// There is no batchNumber, totalValue or lineTotal: the service calculates those.
public class ImportBatchRequest {

    @NotNull(message = "Supplier id is required")
    private Long supplierId;

    @NotBlank(message = "Country of origin is required")
    @Size(max = 100, message = "Country of origin must not exceed 100 characters")
    private String countryOfOrigin;

    @NotNull(message = "Import date is required")
    @PastOrPresent(message = "Import date cannot be in the future")
    private LocalDate importDate;

    @Size(max = 500, message = "Notes must not exceed 500 characters")
    private String notes;

    // @Valid makes Spring also check the rules inside every item
    @NotEmpty(message = "An import batch must contain at least one item")
    @Valid
    private List<ImportBatchItemRequest> items = new ArrayList<>();

    public ImportBatchRequest() { }

    public Long getSupplierId() { return supplierId; }
    public void setSupplierId(Long supplierId) { this.supplierId = supplierId; }
    public String getCountryOfOrigin() { return countryOfOrigin; }
    public void setCountryOfOrigin(String countryOfOrigin) { this.countryOfOrigin = countryOfOrigin; }
    public LocalDate getImportDate() { return importDate; }
    public void setImportDate(LocalDate importDate) { this.importDate = importDate; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public List<ImportBatchItemRequest> getItems() { return items; }
    public void setItems(List<ImportBatchItemRequest> items) { this.items = items; }
}