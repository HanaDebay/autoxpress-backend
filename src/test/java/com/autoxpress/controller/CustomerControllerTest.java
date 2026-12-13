package com.autoxpress.controller;

import com.autoxpress.dto.CustomerRequest;
import com.autoxpress.dto.CustomerResponse;
import com.autoxpress.entity.Customer;
import com.autoxpress.entity.CustomerType;
import com.autoxpress.service.CustomerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(com.autoxpress.TestSecurityConfig.class)
@WebMvcTest(CustomerController.class)
class CustomerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    // A fake CustomerService: no database is involved
    @MockitoBean
    private CustomerService customerService;

    @Test
    void createCustomer_withValidBody_returns201AndTheCustomer() throws Exception {
        // Arrange: the fake service returns a customer when asked to create one
        Customer customer = new Customer();
        customer.setName("Mukasa Auto Garage");
        customer.setCustomerType(CustomerType.ORGANIZATION);
        customer.setPhone("0700123456");
        when(customerService.createCustomer(any(CustomerRequest.class)))
                .thenReturn(new CustomerResponse(customer));

        String json = "{\"name\":\"Mukasa Auto Garage\","
                + "\"customerType\":\"ORGANIZATION\",\"phone\":\"0700123456\"}";

        // Act + Assert
        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Mukasa Auto Garage"))
                .andExpect(jsonPath("$.customerType").value("ORGANIZATION"));
    }

    @Test
    void createCustomer_withMissingName_returns400AndNeverCallsTheService() throws Exception {
        // The name is required (@NotBlank), so this must be rejected before the service runs
        String json = "{\"customerType\":\"INDIVIDUAL\",\"phone\":\"0700123456\"}";

        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        verify(customerService, never()).createCustomer(any(CustomerRequest.class));
    }

    @Test
    void getCustomers_returns200AndAJsonList() throws Exception {
        Customer customer = new Customer();
        customer.setName("Namatovu Sarah");
        customer.setCustomerType(CustomerType.INDIVIDUAL);
        List<CustomerResponse> customers = new ArrayList<>();
        customers.add(new CustomerResponse(customer));
        when(customerService.searchCustomers(null)).thenReturn(customers);

        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Namatovu Sarah"));
    }
}