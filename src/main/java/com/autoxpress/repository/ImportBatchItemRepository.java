package com.autoxpress.repository;

import com.autoxpress.entity.ImportBatchItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ImportBatchItemRepository extends JpaRepository<ImportBatchItem, Long> {

    // Purchase cost history of one product, newest batch first.
    // This is what lets us answer "what did we pay for this tyre in each import?"
    @Query("SELECT i FROM ImportBatchItem i "
            + "WHERE i.product.id = :productId "
            + "ORDER BY i.importBatch.importDate DESC")
    List<ImportBatchItem> findCostHistoryByProductId(@Param("productId") Long productId);
}