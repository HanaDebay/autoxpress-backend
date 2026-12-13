package com.autoxpress.exception;

import com.autoxpress.controller.CustomerController;
import com.autoxpress.entity.Product;
import com.autoxpress.service.CustomerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItems;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(com.autoxpress.TestSecurityConfig.class)
@WebMvcTest(CustomerController.class)
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CustomerService customerService;

    @Test
    void resourceNotFound_returns404WithOurErrorBody() throws Exception {
        when(customerService.getCustomerById(99L))
                .thenThrow(new ResourceNotFoundException("Customer", 99L));

        mockMvc.perform(get("/api/customers/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Customer with id 99 was not found"))
                .andExpect(jsonPath("$.path").value("/api/customers/99"));
    }

    @Test
    void businessRuleViolation_returns400() throws Exception {
        doThrow(new BusinessRuleException("Customer cannot be deleted because they have sales records"))
                .when(customerService).deleteCustomer(1L);

        mockMvc.perform(delete("/api/customers/1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Customer cannot be deleted because they have sales records"));
    }

    @Test
    void insufficientStock_returns409() throws Exception {
        when(customerService.getCustomerById(1L))
                .thenThrow(new InsufficientStockException("Brake pads", 1, 5));

        mockMvc.perform(get("/api/customers/1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("available 1, requested 5")));
    }

    @Test
    void duplicateResource_returns409() throws Exception {
        when(customerService.getCustomerById(1L))
                .thenThrow(new DuplicateResourceException("A clinic service named 'X' already exists"));

        mockMvc.perform(get("/api/customers/1"))
                .andExpect(status().isConflict());
    }

    @Test
    void optimisticLockingFailure_returns409WithRetryMessage() throws Exception {
        when(customerService.getCustomerById(1L))
                .thenThrow(new ObjectOptimisticLockingFailureException(Product.class, 1L));

        mockMvc.perform(get("/api/customers/1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("changed by another user")));
    }

    @Test
    void validationFailure_returns400WithAFieldErrorsList() throws Exception {
        // name and phone are both required
        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerType\":\"INDIVIDUAL\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItems("name", "phone")));
    }

    @Test
    void invalidEnumValue_returns400ListingTheAllowedValues() throws Exception {
        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Mukasa\",\"customerType\":\"COMPANY\",\"phone\":\"0700123456\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("customerType")))
                .andExpect(jsonPath("$.message", containsString("Allowed values")));
    }

    @Test
    void unknownJsonField_returns400() throws Exception {
        // Needs spring.jackson.deserialization.fail-on-unknown-properties=true
        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Mukasa\",\"customerType\":\"INDIVIDUAL\","
                                + "\"phone\":\"0700123456\",\"colour\":\"red\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unknown field 'colour'"));
    }

    @Test
    void invalidQueryParameter_returns400() throws Exception {
        mockMvc.perform(get("/api/customers").param("type", "WRONG"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("parameter 'type'")));
    }

    @Test
    void unexpectedException_returns500WithAGenericMessage() throws Exception {
        // You will see an ERROR log with a stack trace for this test: that is expected
        when(customerService.getCustomerById(1L))
                .thenThrow(new RuntimeException("secret database detail"));

        mockMvc.perform(get("/api/customers/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message")
                        .value("An unexpected error occurred. Please try again or contact support."));
    }

    @Test
    void wrongHttpMethod_returns405NotAGenericServerError() throws Exception {
        // There is no DELETE on the collection URL; the catch-all must not turn this into a 500
        mockMvc.perform(delete("/api/customers"))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void unknownUrl_returns404() throws Exception {
        mockMvc.perform(get("/api/nothing-here"))
                .andExpect(status().isNotFound());
    }
}