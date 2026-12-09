package com.autoxpress.repository;

import com.autoxpress.entity.MovementType;
import com.autoxpress.entity.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    // Full history, newest first
    List<StockMovement> findAllByOrderByMovementDateDesc();

    // History of one product
    List<StockMovement> findByProductIdOrderByMovementDateDesc(Long productId);

    // Only one kind of movement, e.g. all SALE movements
    List<StockMovement> findByMovementTypeOrderByMovementDateDesc(MovementType movementType);

    // Movements caused by one transaction, e.g. referenceType "SALE" and the sale's id
    List<StockMovement> findByReferenceTypeAndReferenceId(String referenceType, Long referenceId);

    // True if the product has any stock history
    boolean existsByProductId(Long productId);
}