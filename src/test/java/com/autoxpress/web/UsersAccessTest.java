package com.autoxpress.web;

import com.autoxpress.config.SecurityConfig;
import com.autoxpress.service.AppUserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Uses the REAL SecurityConfig
@WebMvcTest({UserWebController.class, AccountWebController.class})
@Import(SecurityConfig.class)
class UsersAccessTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AppUserService appUserService;

    @Test
    @WithMockUser(roles = "STAFF")
    void staff_cannotOpenTheUsersPage() throws Exception {
        mockMvc.perform(get("/users")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void admin_canOpenTheUsersPage() throws Exception {
        mockMvc.perform(get("/users")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void staff_cannotDeactivateAUser() throws Exception {
        mockMvc.perform(post("/users/2/deactivate").with(csrf())).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void staff_canOpenTheChangePasswordPage() throws Exception {
        mockMvc.perform(get("/account/password")).andExpect(status().isOk());
    }

    @Test
    void anonymousVisitor_isSentToTheLoginPageFromTheChangePasswordPage() throws Exception {
        mockMvc.perform(get("/account/password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }
}