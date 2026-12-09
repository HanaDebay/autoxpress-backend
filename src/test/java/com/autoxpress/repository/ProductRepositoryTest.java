package com.autoxpress.repository;

import com.autoxpress.entity.Product;
import com.autoxpress.entity.ProductCategory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// @DataJpaTest starts only the database layer and rolls back every test,
// so our real tables stay clean.
// Replace.NONE tells it to use our MySQL instead of an in-memory database.
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ProductRepositoryTest {

    @Autowired
    private ProductRepository productRepository;

    @Test
    void findLowStockProducts_returnsOnlyProductsAtOrBelowReorderLevel() {
        // Arrange: one product below its reorder level, one well stocked
        Product lowProduct = createProduct("TEST low tyre", 2, 5);
        Product okProduct = createProduct("TEST ok tyre", 50, 5);
        productRepository.save(lowProduct);
        productRepository.save(okProduct);

        // Act
        List<Product> lowStock = productRepository.findLowStockProducts();

        // Assert
        assertTrue(containsName(lowStock, "TEST low tyre"));
        assertFalse(containsName(lowStock, "TEST ok tyre"));
    }

    private Product createProduct(String name, int quantity, int reorderLevel) {
        Product product = new Product();
        product.setName(name);
        product.setCategory(ProductCategory.NEW_TYRE);
        product.setBrand("TestBrand");
        product.setSellingPrice(new BigDecimal("100000.00"));
        product.setQuantityInStock(quantity);
        product.setReorderLevel(reorderLevel);
        return product;
    }

    private boolean containsName(List<Product> products, String name) {
        for (Product product : products) {
            if (product.getName().equals(name)) {
                return true;
            }
        }
        return false;
    }
}