package com.autoxpress.dto;

import com.autoxpress.entity.Product;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductResponseTest {

    @Test
    void lowStock_isTrueWhenQuantityEqualsReorderLevel() {
        Product product = createProduct(5, 5);

        ProductResponse response = new ProductResponse(product);

        assertTrue(response.isLowStock());
    }

    @Test
    void lowStock_isFalseWhenQuantityIsAboveReorderLevel() {
        Product product = createProduct(6, 5);

        ProductResponse response = new ProductResponse(product);

        assertFalse(response.isLowStock());
    }

    private Product createProduct(int quantity, int reorderLevel) {
        Product product = new Product();
        product.setName("Test tyre");
        product.setSellingPrice(new BigDecimal("100000.00"));
        product.setQuantityInStock(quantity);
        product.setReorderLevel(reorderLevel);
        return product;
    }
}