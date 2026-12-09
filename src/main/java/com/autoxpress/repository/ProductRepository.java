package com.autoxpress.repository;

import com.autoxpress.entity.Product;
import com.autoxpress.entity.ProductCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    // Derived query: search by name OR brand (two keywords passed in, usually the same text)
    List<Product> findByNameContainingIgnoreCaseOrBrandContainingIgnoreCase(String name, String brand);

    // Derived query: all products in one category
    List<Product> findByCategory(ProductCategory category);

    // Low stock = quantity is at or below the reorder level.
    // Both sides are fields of the same product, so no parameter is needed.
    @Query("SELECT p FROM Product p WHERE p.quantityInStock <= p.reorderLevel ORDER BY p.quantityInStock")
    List<Product> findLowStockProducts();

    // Total number of units in the shop.
    // SUM returns null when the table is empty, so the service must handle null.
    @Query("SELECT SUM(p.quantityInStock) FROM Product p")
    Long sumTotalStock();
}