package com.autoxpress.web;

import com.autoxpress.config.SecurityConfig;
import com.autoxpress.controller.CustomerController;
import com.autoxpress.service.CustomerService;
import com.autoxpress.service.ImportService;
import com.autoxpress.service.ProductService;
import com.autoxpress.service.SupplierService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

// Uses the REAL SecurityConfig. @WithMockUser pretends that a user with a role is signed in.
@WebMvcTest({LoginWebController.class, CustomerWebController.class, ProductWebController.class,
        ImportWebController.class, CustomerController.class})
@Import(SecurityConfig.class)
class SecurityRulesTest {

    @Autowired
    private MockMvc mockMvc;

    // The controllers need these services; we do not care what they do, only who may call the controllers
    @MockitoBean
    private CustomerService customerService;

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private ImportService importService;

    @MockitoBean
    private SupplierService supplierService;

    // ---------- Web pages ----------

    @Test
    void anonymousVisitor_isSentToTheLoginPage() throws Exception {
        mockMvc.perform(get("/customers"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void theLoginPage_isPublic() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"))
                .andExpect(content().string(containsString("Sign in")));
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void staff_canOpenTheCustomersPage_andSeesTheLogoutButtonButNotTheImportsLink() throws Exception {
        mockMvc.perform(get("/customers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Logout")))
                .andExpect(content().string(not(containsString("href=\"/imports\""))));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void admin_seesTheImportsLinkInTheMenu() throws Exception {
        mockMvc.perform(get("/customers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/imports\"")));
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void staff_cannotOpenTheImportsPage() throws Exception {
        mockMvc.perform(get("/imports")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void admin_canOpenTheImportsPage() throws Exception {
        mockMvc.perform(get("/imports")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void staff_canSubmitTheCustomerForm() throws Exception {
        // Allowed. The empty form is then rejected by validation, which redirects back to the list.
        mockMvc.perform(post("/customers").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/customers"));
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void staff_cannotRegisterAProduct() throws Exception {
        mockMvc.perform(post("/products").with(csrf())).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void admin_canSubmitTheProductForm() throws Exception {
        mockMvc.perform(post("/products").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/products"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void aFormSentWithoutACsrfToken_isRejectedEvenForAnAdmin() throws Exception {
        mockMvc.perform(post("/products")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void staff_cannotDeleteACustomer() throws Exception {
        mockMvc.perform(post("/customers/1/delete").with(csrf())).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void admin_canDeleteACustomer() throws Exception {
        mockMvc.perform(post("/customers/1/delete").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/customers"));
    }

    // ---------- REST API ----------

    @Test
    void anonymousApiRequest_gets401() throws Exception {
        mockMvc.perform(get("/api/customers")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void staff_canReadCustomersThroughTheApi() throws Exception {
        mockMvc.perform(get("/api/customers")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void staff_cannotDeleteACustomerThroughTheApi() throws Exception {
        mockMvc.perform(delete("/api/customers/1")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void admin_canDeleteACustomerThroughTheApi() throws Exception {
        mockMvc.perform(delete("/api/customers/1")).andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void staff_cannotRegisterAnImportThroughTheApi() throws Exception {
        mockMvc.perform(post("/api/imports").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }
}