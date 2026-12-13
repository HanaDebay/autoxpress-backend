package com.autoxpress.repository;

import com.autoxpress.entity.ImportBatch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ImportBatchRepository extends JpaRepository<ImportBatch, Long> {

    Optional<ImportBatch> findByBatchNumber(String batchNumber);

    boolean existsByBatchNumber(String batchNumber);

    // Newest imports.html first
    List<ImportBatch> findAllByOrderByImportDateDesc();

    // "supplier.id" is written as SupplierId in a method name
    List<ImportBatch> findBySupplierIdOrderByImportDateDesc(Long supplierId);

    // Used to build the next batch number, e.g. BATCH-2026-0007
    long countByBatchNumberStartingWith(String prefix);

    // True if the supplier has at least one import batch
    boolean existsBySupplierId(Long supplierId);
}