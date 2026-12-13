package com.autoxpress.web;

import com.autoxpress.TestSecurityConfig;
import com.autoxpress.dto.ClinicServiceRequest;
import com.autoxpress.dto.ClinicServiceResponse;
import com.autoxpress.entity.ClinicService;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.DuplicateResourceException;
import com.autoxpress.service.ClinicCatalogueService;
import org.junit.jupiter.api.Test;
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

@WebMvcTest(ClinicServiceWebController.class)
@Import(TestSecurityConfig.class)
class ClinicServiceWebControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ClinicCatalogueService clinicCatalogueService;

    @Test
    void showServices_rendersThePriceList() throws Exception {
        ClinicService service = new ClinicService();
        ReflectionTestUtils.setField(service, "id", 1L);
        service.setName("Puncture repair");
        service.setStandardCharge(new BigDecimal("15000.00"));
        List<ClinicServiceResponse> services = new ArrayList<>();
        services.add(new ClinicServiceResponse(service));
        when(clinicCatalogueService.searchServices(null)).thenReturn(services);

        mockMvc.perform(get("/clinic/services"))
                .andExpect(status().isOk())
                .andExpect(view().name("clinic-services"))
                .andExpect(content().string(containsString("Puncture repair")))
                .andExpect(content().string(containsString("15,000")));
    }

    @Test
    void addService_whenTheNameAlreadyExists_showsTheBackendMessage() throws Exception {
        String message = "A clinic service named 'Puncture repair' already exists";
        when(clinicCatalogueService.createService(any(ClinicServiceRequest.class)))
                .thenThrow(new DuplicateResourceException(message));

        mockMvc.perform(post("/clinic/services")
                        .param("name", "Puncture repair")
                        .param("standardCharge", "15000"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clinic/services"))
                .andExpect(flash().attribute("errorMessage", message));
    }

    @Test
    void addService_withoutACharge_isRejectedBeforeReachingTheService() throws Exception {
        mockMvc.perform(post("/clinic/services").param("name", "Tyre rotation"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("errorMessage"));

        verify(clinicCatalogueService, never()).createService(any(ClinicServiceRequest.class));
    }

    @Test
    void deleteService_whenItWasUsedOnAJob_showsTheBackendMessage() throws Exception {
        String message = "Clinic service cannot be deleted because it has been used on clinic jobs";
        doThrow(new BusinessRuleException(message)).when(clinicCatalogueService).deleteService(1L);

        mockMvc.perform(post("/clinic/services/1/delete"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clinic/services"))
                .andExpect(flash().attribute("errorMessage", message));
    }
}