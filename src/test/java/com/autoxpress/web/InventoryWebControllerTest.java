package com.autoxpress.web;

import com.autoxpress.TestSecurityConfig;
import com.autoxpress.dto.InventoryReportResponse;
import com.autoxpress.dto.ProductResponse;
import com.autoxpress.dto.StockAdjustmentRequest;
import com.autoxpress.dto.StockMovementResponse;
import com.autoxpress.entity.MovementType;
import com.autoxpress.entity.Product;
import com.autoxpress.entity.ProductCategory;
import com.autoxpress.entity.StockMovement;
import com.autoxpress.exception.InsufficientStockException;
import com.autoxpress.exception.ResourceNotFoundException;
import com.autoxpress.service.InventoryService;
import com.autoxpress.service.ProductService;
import com.autoxpress.service.ReportService;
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
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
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

@WebMvcTest(InventoryWebController.class)
@Import(TestSecurityConfig.class)
class InventoryWebControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private InventoryService inventoryService;

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private ReportService reportService;

    @Test
    void showStock_rendersTheSummaryAndTheStockTable() throws Exception {
        List<ProductResponse> products = new ArrayList<>();
        products.add(createProductResponse(1L, "Brake pads front (Toyota Corolla)", 2, 5));
        when(productService.searchProducts(null)).thenReturn(products);
        when(reportService.getInventoryReport()).thenReturn(createSummary());

        mockMvc.perform(get("/inventory"))
                .andExpect(status().isOk())
                .andExpect(view().name("inventory"))
                .andExpect(content().string(containsString("Brake pads front (Toyota Corolla)")))
                .andExpect(content().string(containsString("Low stock")))
                .andExpect(content().string(containsString("24,960,000")));
    }

    @Test
    void showStock_withLowOnly_hidesTheProductsThatAreWellStocked() throws Exception {
        List<ProductResponse> products = new ArrayList<>();
        products.add(createProductResponse(1L, "Brake pads front (Toyota Corolla)", 2, 5));
        products.add(createProductResponse(2L, "Oil filter (Toyota)", 20, 5));
        when(productService.searchProducts(null)).thenReturn(products);
        when(reportService.getInventoryReport()).thenReturn(createSummary());

        mockMvc.perform(get("/inventory").param("lowOnly", "true"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Brake pads front (Toyota Corolla)")))
                .andExpect(content().string(not(containsString("Oil filter (Toyota)"))));
    }

    @Test
    void adjustStock_withValidData_passesTheFormValuesToTheService() throws Exception {
        when(inventoryService.recordAdjustment(any(StockAdjustmentRequest.class)))
                .thenReturn(createMovementResponse("Oil filter (Toyota)", MovementType.ADJUSTMENT_OUT, 2));

        mockMvc.perform(post("/inventory/adjustments")
                        .param("productId", "7")
                        .param("adjustmentType", "ADJUSTMENT_OUT")
                        .param("quantity", "2")
                        .param("description", "Damaged boxes"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inventory"))
                .andExpect(flash().attribute("successMessage", "Stock was adjusted for 'Oil filter (Toyota)'"));

        ArgumentCaptor<StockAdjustmentRequest> captor = ArgumentCaptor.forClass(StockAdjustmentRequest.class);
        verify(inventoryService).recordAdjustment(captor.capture());
        assertEquals(7L, captor.getValue().getProductId());
        assertEquals(MovementType.ADJUSTMENT_OUT, captor.getValue().getAdjustmentType());
        assertEquals(2, captor.getValue().getQuantity());
        assertEquals("Damaged boxes", captor.getValue().getDescription());
    }

    @Test
    void adjustStock_withoutAReason_isRejectedBeforeReachingTheService() throws Exception {
        mockMvc.perform(post("/inventory/adjustments")
                        .param("productId", "7")
                        .param("adjustmentType", "ADJUSTMENT_OUT")
                        .param("quantity", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("errorMessage"));

        verify(inventoryService, never()).recordAdjustment(any(StockAdjustmentRequest.class));
    }

    @Test
    void adjustStock_whenStockWouldGoNegative_showsTheBackendMessage() throws Exception {
        when(inventoryService.recordAdjustment(any(StockAdjustmentRequest.class)))
                .thenThrow(new InsufficientStockException("Oil filter (Toyota)", 1, 5));

        mockMvc.perform(post("/inventory/adjustments")
                        .param("productId", "7")
                        .param("adjustmentType", "ADJUSTMENT_OUT")
                        .param("quantity", "5")
                        .param("description", "Damaged boxes"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inventory"))
                .andExpect(flash().attribute("errorMessage",
                        "Insufficient stock for 'Oil filter (Toyota)': available 1, requested 5"));
    }

    @Test
    void showMovements_rendersTheHistory() throws Exception {
        List<StockMovementResponse> movements = new ArrayList<>();
        movements.add(createMovementResponse("Brake pads front (Toyota Corolla)", MovementType.SALE, 4));
        when(inventoryService.getAllMovements()).thenReturn(movements);

        mockMvc.perform(get("/inventory/movements"))
                .andExpect(status().isOk())
                .andExpect(view().name("inventory-movements"))
                .andExpect(content().string(containsString("Brake pads front (Toyota Corolla)")))
                .andExpect(content().string(containsString("Sale INV-20261203-0001")));
    }

    @Test
    void showMovements_forAnUnknownProduct_showsAnErrorMessageOnThePage() throws Exception {
        when(inventoryService.getMovementsByProduct(99L))
                .thenThrow(new ResourceNotFoundException("Product", 99L));

        mockMvc.perform(get("/inventory/movements").param("productId", "99"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Product with id 99 was not found")));
    }

    private ProductResponse createProductResponse(long id, String name, int quantity, int reorderLevel) {
        Product product = new Product();
        ReflectionTestUtils.setField(product, "id", id);
        product.setName(name);
        product.setCategory(ProductCategory.SPARE_PART);
        product.setSellingPrice(new BigDecimal("85000.00"));
        product.setQuantityInStock(quantity);
        product.setReorderLevel(reorderLevel);
        return new ProductResponse(product);
    }

    private InventoryReportResponse createSummary() {
        InventoryReportResponse summary = new InventoryReportResponse();
        summary.setTotalProducts(10);
        summary.setTotalUnitsInStock(214);
        summary.setLowStockCount(2);
        summary.setOutOfStockCount(0);
        summary.setStockValueAtSellingPrice(new BigDecimal("24960000.00"));
        return summary;
    }

    private StockMovementResponse createMovementResponse(String productName, MovementType type, int quantity) {
        Product product = new Product();
        ReflectionTestUtils.setField(product, "id", 7L);
        product.setName(productName);

        StockMovement movement = new StockMovement();
        movement.setProduct(product);
        movement.setMovementType(type);
        movement.setQuantity(quantity);
        movement.setReferenceType("SALE");
        movement.setDescription("Sale INV-20261203-0001");
        return new StockMovementResponse(movement);
    }
}