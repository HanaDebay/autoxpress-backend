package com.autoxpress.web;

import com.autoxpress.TestSecurityConfig;
import com.autoxpress.dto.CustomerRequest;
import com.autoxpress.dto.CustomerResponse;
import com.autoxpress.entity.Customer;
import com.autoxpress.entity.CustomerType;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.service.CustomerService;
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
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(CustomerWebController.class)
@Import(TestSecurityConfig.class)
class CustomerWebControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CustomerService customerService;

    @Test
    void showCustomers_rendersThePageWithTheCustomers() throws Exception {
        Customer customer = new Customer();
        // Entities have no setId (ids come from the database), so the test sets it directly
        ReflectionTestUtils.setField(customer, "id", 1L);
        customer.setName("Mukasa Auto Garage");
        customer.setCustomerType(CustomerType.ORGANIZATION);
        customer.setPhone("0700123456");
        List<CustomerResponse> customers = new ArrayList<>();
        customers.add(new CustomerResponse(customer));
        when(customerService.searchCustomers(null)).thenReturn(customers);

        mockMvc.perform(get("/customers"))
                .andExpect(status().isOk())
                .andExpect(view().name("customers"))
                .andExpect(model().attributeExists("customers"))
                .andExpect(content().string(containsString("Mukasa Auto Garage")));
    }

    @Test
    void addCustomer_withValidData_savesAndRedirectsWithASuccessMessage() throws Exception {
        Customer saved = new Customer();
        saved.setName("Nabirye Grace");
        saved.setCustomerType(CustomerType.INDIVIDUAL);
        saved.setPhone("0782334455");
        when(customerService.createCustomer(any(CustomerRequest.class)))
                .thenReturn(new CustomerResponse(saved));

        mockMvc.perform(post("/customers")
                        .param("name", "Nabirye Grace")
                        .param("customerType", "INDIVIDUAL")
                        .param("phone", "0782334455"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/customers"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(customerService).createCustomer(any(CustomerRequest.class));
    }

    @Test
    void addCustomer_withOnlySpacesAsName_isRejectedBeforeReachingTheService() throws Exception {
        mockMvc.perform(post("/customers")
                        .param("name", "   ")
                        .param("customerType", "INDIVIDUAL")
                        .param("phone", "0782334455"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("errorMessage"));

        verify(customerService, never()).createCustomer(any(CustomerRequest.class));
    }

    @Test
    void deleteCustomer_whenTheBackendRefuses_showsTheBackendMessage() throws Exception {
        doThrow(new BusinessRuleException("Customer cannot be deleted because they have sales records"))
                .when(customerService).deleteCustomer(1L);

        mockMvc.perform(post("/customers/1/delete"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/customers"))
                .andExpect(flash().attribute("errorMessage",
                        "Customer cannot be deleted because they have sales records"));
    }
}