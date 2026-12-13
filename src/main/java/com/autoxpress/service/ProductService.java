package com.autoxpress.service;

import com.autoxpress.dto.ProductRequest;
import com.autoxpress.dto.ProductResponse;
import com.autoxpress.entity.Product;
import com.autoxpress.entity.ProductCategory;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.ResourceNotFoundException;
import com.autoxpress.repository.ProductRepository;
import com.autoxpress.repository.StockMovementRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final StockMovementRepository stockMovementRepository;

    public ProductService(ProductRepository productRepository,
                          StockMovementRepository stockMovementRepository) {
        this.productRepository = productRepository;
        this.stockMovementRepository = stockMovementRepository;
    }

    public List<ProductResponse> getAllProducts() {
        List<Product> products = productRepository.findAll(Sort.by("name"));
        return toResponseList(products);
    }

    public ProductResponse getProductById(Long id) {
        Product product = findProductOrThrow(id);
        return new ProductResponse(product);
    }

    // Search by name or brand. An empty keyword returns every product.
    public List<ProductResponse> searchProducts(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return getAllProducts();
        }
        String cleanKeyword = keyword.trim();
        // The same text is checked against the name and against the brand
        List<Product> products = productRepository
                .findByNameContainingIgnoreCaseOrBrandContainingIgnoreCase(cleanKeyword, cleanKeyword);
        return toResponseList(products);
    }

    public List<ProductResponse> getProductsByCategory(ProductCategory category) {
        List<Product> products = productRepository.findByCategory(category);
        return toResponseList(products);
    }

    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        Product product = new Product();
        copyRequestToProduct(request, product);
        // A new product always starts with zero stock.
        // Stock arrives only through an import batch (or a stock adjustment).
        product.setQuantityInStock(0);
        Product savedProduct = productRepository.save(product);
        return new ProductResponse(savedProduct);
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        Product product = findProductOrThrow(id);
        // copyRequestToProduct never touches quantityInStock,
        // so an update cannot be used to change stock secretly.
        // Changing sellingPrice here does not affect old sales: SaleItem keeps its own copy.
        copyRequestToProduct(request, product);
        Product savedProduct = productRepository.save(product);
        return new ProductResponse(savedProduct);
    }

    @Transactional
    public void deleteProduct(Long id) {
        Product product = findProductOrThrow(id);

        // Business rule: any product with stock history (imports.html, sales, adjustments)
        // must stay in the system, because those records point to it
        if (stockMovementRepository.existsByProductId(id)) {
            throw new BusinessRuleException(
                    "Product cannot be deleted because it has stock history");
        }

        productRepository.delete(product);
    }

    // Public so that ImportService, SaleService and InventoryService can reuse it
    public Product findProductOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
    }

    // Copies the editable fields. Quantity is deliberately NOT copied.
    private void copyRequestToProduct(ProductRequest request, Product product) {
        product.setName(request.getName().trim());
        product.setCategory(request.getCategory());
        product.setBrand(request.getBrand());
        product.setDescription(request.getDescription());
        product.setSellingPrice(request.getSellingPrice());
        product.setReorderLevel(request.getReorderLevel());
    }

    private List<ProductResponse> toResponseList(List<Product> products) {
        List<ProductResponse> responses = new ArrayList<>();
        for (Product product : products) {
            responses.add(new ProductResponse(product));
        }
        return responses;
    }
}