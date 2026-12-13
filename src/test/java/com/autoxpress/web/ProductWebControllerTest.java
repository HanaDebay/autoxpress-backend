package com.autoxpress.web;

import com.autoxpress.TestSecurityConfig;
import com.autoxpress.dto.ProductRequest;
import com.autoxpress.dto.ProductResponse;
import com.autoxpress.entity.Product;
import com.autoxpress.entity.ProductCategory;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.service.ProductService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(ProductWebController.class)
@Import(TestSecurityConfig.class)
class ProductWebControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    @Test
    void showProducts_rendersTheTableWithTheStockStatus() throws Exception {
        // 2 in stock with a reorder level of 5, so the product is "low stock"
        Product product = new Product();
        ReflectionTestUtils.setField(product, "id", 1L);
        product.setName("Michelin Primacy 205/55R16");
        product.setCategory(ProductCategory.NEW_TYRE);
        product.setSellingPrice(new BigDecimal("350000.00"));
        product.setQuantityInStock(2);
        product.setReorderLevel(5);
        List<ProductResponse> products = new ArrayList<>();
        products.add(new ProductResponse(product));
        when(productService.searchProducts(null)).thenReturn(products);

        mockMvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(view().name("products"))
                .andExpect(content().string(containsString("Michelin Primacy 205/55R16")))
                .andExpect(content().string(containsString("Low stock")))
                .andExpect(content().string(containsString("350,000")));
    }

    @Test
    void addProduct_withValidData_savesAndRedirectsWithASuccessMessage() throws Exception {
        Product saved = new Product();
        saved.setName("Dunlop SP Sport 215/60R16");
        saved.setCategory(ProductCategory.NEW_TYRE);
        saved.setSellingPrice(new BigDecimal("330000.00"));
        when(productService.createProduct(any(ProductRequest.class)))
                .thenReturn(new ProductResponse(saved));

        mockMvc.perform(post("/products")
                        .param("name", "Dunlop SP Sport 215/60R16")
                        .param("category", "NEW_TYRE")
                        .param("brand", "Dunlop")
                        .param("sellingPrice", "330000")
                        .param("reorderLevel", "4"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/products"))
                .andExpect(flash().attributeExists("successMessage"));

        // The form values reached the service correctly
        ArgumentCaptor<ProductRequest> captor = ArgumentCaptor.forClass(ProductRequest.class);
        verify(productService).createProduct(captor.capture());
        assertEquals(0, new BigDecimal("330000").compareTo(captor.getValue().getSellingPrice()));
        assertEquals(4, captor.getValue().getReorderLevel());
        assertEquals(ProductCategory.NEW_TYRE, captor.getValue().getCategory());
    }

    @Test
    void addProduct_withoutACategory_isRejectedBeforeReachingTheService() throws Exception {
        mockMvc.perform(post("/products")
                        .param("name", "Mystery product")
                        .param("sellingPrice", "10000")
                        .param("reorderLevel", "0"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("errorMessage"));

        verify(productService, never()).createProduct(any(ProductRequest.class));
    }

    @Test
    void deleteProduct_whenItHasStockHistory_showsTheBackendMessage() throws Exception {
        doThrow(new BusinessRuleException("Product cannot be deleted because it has stock history"))
                .when(productService).deleteProduct(1L);

        mockMvc.perform(post("/products/1/delete"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/products"))
                .andExpect(flash().attribute("errorMessage",
                        "Product cannot be deleted because it has stock history"));
    }
}