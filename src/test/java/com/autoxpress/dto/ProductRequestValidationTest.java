package com.autoxpress.dto;

import com.autoxpress.entity.ProductCategory;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductRequestValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void validRequest_hasNoViolations() {
        Set<ConstraintViolation<ProductRequest>> violations =
                validator.validate(createRequest("Michelin 205/55R16", "350000.00"));

        assertTrue(violations.isEmpty());
    }

    @Test
    void sellingPriceWithThreeDecimals_isRejected() {
        Set<ConstraintViolation<ProductRequest>> violations =
                validator.validate(createRequest("Michelin 205/55R16", "350000.999"));

        assertEquals(1, violations.size());
        assertEquals("Selling price can have at most 2 decimal places",
                violations.iterator().next().getMessage());
    }

    @Test
    void blankName_isRejected() {
        Set<ConstraintViolation<ProductRequest>> violations =
                validator.validate(createRequest("   ", "350000.00"));

        assertEquals(1, violations.size());
        assertEquals("Product name is required", violations.iterator().next().getMessage());
    }

    private ProductRequest createRequest(String name, String price) {
        ProductRequest request = new ProductRequest();
        request.setName(name);
        request.setCategory(ProductCategory.NEW_TYRE);
        request.setSellingPrice(new BigDecimal(price));
        request.setReorderLevel(4);
        return request;
    }
}