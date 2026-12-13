package com.autoxpress.controller;

import com.autoxpress.dto.ProductRequest;
import com.autoxpress.dto.ProductResponse;
import com.autoxpress.entity.ProductCategory;
import com.autoxpress.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    // GET /api/products                        all products
    // GET /api/products?search=michelin        search by name or brand
    // GET /api/products?category=USED_TYRE     filter by category (used first if both are given)
    @GetMapping
    public List<ProductResponse> getProducts(@RequestParam(required = false) String search,
                                             @RequestParam(required = false) ProductCategory category) {
        if (category != null) {
            return productService.getProductsByCategory(category);
        }
        return productService.searchProducts(search);
    }

    @GetMapping("/{id}")
    public ProductResponse getProduct(@PathVariable Long id) {
        return productService.getProductById(id);
    }

    // A new product starts with zero stock. Stock arrives through POST /api/imports.html.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse createProduct(@Valid @RequestBody ProductRequest request) {
        return productService.createProduct(request);
    }

    // Updates product details and price. It cannot change stock.
    @PutMapping("/{id}")
    public ProductResponse updateProduct(@PathVariable Long id,
                                         @Valid @RequestBody ProductRequest request) {
        return productService.updateProduct(id, request);
    }

    // Refused if the product has any stock history
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
    }
}