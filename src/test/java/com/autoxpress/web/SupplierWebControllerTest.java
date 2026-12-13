package com.autoxpress.web;

import com.autoxpress.TestSecurityConfig;
import com.autoxpress.dto.SupplierRequest;
import com.autoxpress.dto.SupplierResponse;
import com.autoxpress.entity.Supplier;
import com.autoxpress.service.SupplierService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(SupplierWebController.class)
@Import(TestSecurityConfig.class)
class SupplierWebControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SupplierService supplierService;

    @Test
    void showSuppliers_rendersThePageWithTheSuppliers() throws Exception {
        Supplier supplier = new Supplier();
        ReflectionTestUtils.setField(supplier, "id", 1L);
        supplier.setName("Milano Tyre Export Srl");
        supplier.setCountry("Italy");
        List<SupplierResponse> suppliers = new ArrayList<>();
        suppliers.add(new SupplierResponse(supplier));
        when(supplierService.searchSuppliers(null)).thenReturn(suppliers);

        mockMvc.perform(get("/suppliers"))
                .andExpect(status().isOk())
                .andExpect(view().name("suppliers"))
                .andExpect(content().string(containsString("Milano Tyre Export Srl")));
    }

    @Test
    void addSupplier_withoutACountry_isRejectedBeforeReachingTheService() throws Exception {
        mockMvc.perform(post("/suppliers").param("name", "Hamburg Autoteile GmbH"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("errorMessage"));

        verify(supplierService, never()).createSupplier(any(SupplierRequest.class));
    }
}