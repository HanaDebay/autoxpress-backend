package com.autoxpress.web;

import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.service.AppUserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@Import(com.autoxpress.TestSecurityConfig.class)
@WebMvcTest(AccountWebController.class)
@WithMockUser(username = "grace", roles = "STAFF")
class AccountWebControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AppUserService appUserService;

    @Test
    void showPasswordForm_rendersThePage() throws Exception {
        mockMvc.perform(get("/account/password"))
                .andExpect(status().isOk())
                .andExpect(view().name("account-password"))
                .andExpect(content().string(containsString("Change password")));
    }

    @Test
    void changePassword_whenTheConfirmationDiffers_isRefusedBeforeReachingTheService() throws Exception {
        mockMvc.perform(post("/account/password")
                        .param("currentPassword", "Old12345")
                        .param("newPassword", "NewPass123")
                        .param("confirmPassword", "Different123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/account/password"))
                .andExpect(flash().attribute("errorMessage",
                        "The new password and its confirmation are different"));

        verify(appUserService, never()).changeOwnPassword(anyString(), anyString(), anyString());
    }

    @Test
    void changePassword_withMatchingPasswords_changesThePasswordOfTheSignedInUser() throws Exception {
        mockMvc.perform(post("/account/password")
                        .param("currentPassword", "Old12345")
                        .param("newPassword", "NewPass123")
                        .param("confirmPassword", "NewPass123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"))
                .andExpect(flash().attribute("successMessage", "Your password was changed"));

        verify(appUserService).changeOwnPassword("grace", "Old12345", "NewPass123");
    }

    @Test
    void changePassword_withAWrongCurrentPassword_showsTheBackendMessage() throws Exception {
        doThrow(new BusinessRuleException("Your current password is incorrect"))
                .when(appUserService).changeOwnPassword("grace", "Wrong1234", "NewPass123");

        mockMvc.perform(post("/account/password")
                        .param("currentPassword", "Wrong1234")
                        .param("newPassword", "NewPass123")
                        .param("confirmPassword", "NewPass123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/account/password"))
                .andExpect(flash().attribute("errorMessage", "Your current password is incorrect"));
    }
}