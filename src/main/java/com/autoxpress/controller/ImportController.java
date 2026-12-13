package com.autoxpress.controller;

import com.autoxpress.dto.ImportBatchRequest;
import com.autoxpress.dto.ImportBatchResponse;
import com.autoxpress.service.ImportService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Imports can be registered and read, but never edited or deleted:
// a received batch is historical fact. Mistakes are corrected with stock adjustments.
@RestController
@RequestMapping("/api/imports.html")
public class ImportController {

    private final ImportService importService;

    public ImportController(ImportService importService) {
        this.importService = importService;
    }

    // GET /api/imports.html                 all imports.html, newest first
    // GET /api/imports.html?supplierId=1    imports.html from one supplier
    @GetMapping
    public List<ImportBatchResponse> getImports(@RequestParam(required = false) Long supplierId) {
        if (supplierId != null) {
            return importService.getImportsBySupplier(supplierId);
        }
        return importService.getAllImports();
    }

    @GetMapping("/{id}")
    public ImportBatchResponse getImport(@PathVariable Long id) {
        return importService.getImportById(id);
    }

    // Registers the batch and increases stock, all in one transaction
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ImportBatchResponse createImport(@Valid @RequestBody ImportBatchRequest request) {
        return importService.createImport(request);
    }
}