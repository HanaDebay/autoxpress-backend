package com.autoxpress.web;

import com.autoxpress.TestSecurityConfig;
import com.autoxpress.dto.ImportBatchRequest;
import com.autoxpress.dto.ImportBatchResponse;
import com.autoxpress.entity.ImportBatch;
import com.autoxpress.entity.ImportBatchItem;
import com.autoxpress.entity.Product;
import com.autoxpress.entity.Supplier;
import com.autoxpress.exception.ResourceNotFoundException;
import com.autoxpress.service.ImportService;
import com.autoxpress.service.ProductService;
import com.autoxpress.service.SupplierService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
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

@WebMvcTest(ImportWebController.class)
@Import(TestSecurityConfig.class)
class ImportWebControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ImportService importService;

    @MockitoBean
    private SupplierService supplierService;

    @MockitoBean
    private ProductService productService;

    @Test
    void showImports_rendersTheBatchAndItsProducts() throws Exception {
        List<ImportBatchResponse> imports = new ArrayList<>();
        imports.add(createImportResponse());
        when(importService.getAllImports()).thenReturn(imports);

        mockMvc.perform(get("/imports"))
                .andExpect(status().isOk())
                .andExpect(view().name("imports"))
                .andExpect(content().string(containsString("BATCH-2026-0006")))
                .andExpect(content().string(containsString("Alternator (Toyota Hilux/Prado)")))
                .andExpect(content().string(containsString("1,240,000")));
    }

    @Test
    void registerImport_buildsTheItemListFromTheIndexedFormFields() throws Exception {
        when(importService.createImport(any(ImportBatchRequest.class))).thenReturn(createImportResponse());

        mockMvc.perform(post("/imports")
                        .param("supplierId", "2")
                        .param("countryOfOrigin", "Germany")
                        .param("importDate", "2026-12-05")
                        .param("items[0].productId", "9")
                        .param("items[0].quantity", "4")
                        .param("items[0].unitPurchaseCost", "310000.00")
                        .param("items[0].unitSellingPrice", "450000.00")
                        .param("items[1].productId", "6")
                        .param("items[1].quantity", "10")
                        .param("items[1].unitPurchaseCost", "50000.00")
                        .param("items[1].unitSellingPrice", ""))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/imports"))
                .andExpect(flash().attributeExists("successMessage"));

        ArgumentCaptor<ImportBatchRequest> captor = ArgumentCaptor.forClass(ImportBatchRequest.class);
        verify(importService).createImport(captor.capture());
        ImportBatchRequest request = captor.getValue();

        // The date was read in yyyy-MM-dd format and both lines arrived in order
        assertEquals(LocalDate.of(2026, 12, 5), request.getImportDate());
        assertEquals(2, request.getItems().size());
        assertEquals(9L, request.getItems().get(0).getProductId());
        assertEquals(10, request.getItems().get(1).getQuantity());
        // An empty optional price box becomes "no price"
        assertNull(request.getItems().get(1).getUnitSellingPrice());
    }

    @Test
    void registerImport_withNoProducts_isRejectedBeforeReachingTheService() throws Exception {
        mockMvc.perform(post("/imports")
                        .param("supplierId", "2")
                        .param("countryOfOrigin", "Germany")
                        .param("importDate", "2026-12-05"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("errorMessage"));

        verify(importService, never()).createImport(any(ImportBatchRequest.class));
    }

    @Test
    void registerImport_whenAProductDoesNotExist_showsTheBackendMessage() throws Exception {
        when(importService.createImport(any(ImportBatchRequest.class)))
                .thenThrow(new ResourceNotFoundException("Product", 99L));

        mockMvc.perform(post("/imports")
                        .param("supplierId", "2")
                        .param("countryOfOrigin", "Germany")
                        .param("importDate", "2026-12-05")
                        .param("items[0].productId", "99")
                        .param("items[0].quantity", "4")
                        .param("items[0].unitPurchaseCost", "310000.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("errorMessage", "Product with id 99 was not found"));
    }

    // Builds a response like the one ImportService returns
    private ImportBatchResponse createImportResponse() {
        Supplier supplier = new Supplier();
        ReflectionTestUtils.setField(supplier, "id", 2L);
        supplier.setName("Hamburg Autoteile GmbH");

        Product product = new Product();
        ReflectionTestUtils.setField(product, "id", 9L);
        product.setName("Alternator (Toyota Hilux/Prado)");

        ImportBatchItem item = new ImportBatchItem();
        item.setProduct(product);
        item.setQuantity(4);
        item.setUnitPurchaseCost(new BigDecimal("310000.00"));
        item.setLineTotal(new BigDecimal("1240000.00"));

        ImportBatch batch = new ImportBatch();
        batch.setBatchNumber("BATCH-2026-0006");
        batch.setSupplier(supplier);
        batch.setCountryOfOrigin("Germany");
        batch.setImportDate(LocalDate.of(2026, 12, 5));
        batch.setTotalValue(new BigDecimal("1240000.00"));
        batch.addItem(item);
        return new ImportBatchResponse(batch);
    }
}