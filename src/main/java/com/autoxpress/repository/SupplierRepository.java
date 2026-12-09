package com.autoxpress.repository;

import com.autoxpress.entity.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    // Search by supplier name, country or contact person
    @Query("SELECT s FROM Supplier s "
            + "WHERE LOWER(s.name) LIKE LOWER(CONCAT('%', :keyword, '%')) "
            + "OR LOWER(s.country) LIKE LOWER(CONCAT('%', :keyword, '%')) "
            + "OR LOWER(s.contactPerson) LIKE LOWER(CONCAT('%', :keyword, '%')) "
            + "ORDER BY s.name")
    List<Supplier> search(@Param("keyword") String keyword);
}