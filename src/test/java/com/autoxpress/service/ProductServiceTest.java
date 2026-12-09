package com.autoxpress.service;

import com.autoxpress.dto.ProductRequest;
import com.autoxpress.dto.ProductResponse;
import com.autoxpress.entity.Product;
import com.autoxpress.entity.ProductCategory;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.repository.ProductRepository;
import com.autoxpress.repository.StockMovementRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private StockMovementRepository stockMovementRepository;

    @InjectMocks
    private ProductService productService;

    @Test
    void createProduct_alwaysStartsWithZeroStock() {
        // Arrange
        ProductRequest request = new ProductRequest();
        request.setName("Michelin 205/55R16");
        request.setCategory(ProductCategory.NEW_TYRE);
        request.setBrand("Michelin");
        request.setSellingPrice(new BigDecimal("350000.00"));
        request.setReorderLevel(4);

        // The fake repository returns the same product it was given,
        // like a real database would (apart from adding an id)
        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        ProductResponse response = productService.createProduct(request);

        // Assert: a brand-new product has no stock until an import happens
        assertEquals(0, response.getQuantityInStock());
        assertEquals("Michelin 205/55R16", response.getName());
        assertEquals(4, response.getReorderLevel());
    }

    @Test
    void deleteProduct_whenProductHasStockHistory_throwsAndDoesNotDelete() {
        // Arrange: the product exists and has stock movements
        Product product = new Product();
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(stockMovementRepository.existsByProductId(1L)).thenReturn(true);

        // Act + Assert
        assertThrows(BusinessRuleException.class,
                () -> productService.deleteProduct(1L));
        verify(productRepository, never()).delete(any(Product.class));
    }
}