package com.autoxpress.web;

import com.autoxpress.dto.AppUserResponse;
import com.autoxpress.dto.UserRequest;
import com.autoxpress.dto.UserUpdateRequest;
import com.autoxpress.entity.AppUser;
import com.autoxpress.entity.Role;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.DuplicateResourceException;
import com.autoxpress.service.AppUserService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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

@Import(com.autoxpress.TestSecurityConfig.class)
@WebMvcTest(UserWebController.class)
@WithMockUser(username = "admin", roles = "ADMIN")
class UserWebControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AppUserService appUserService;

    @Test
    void showUsers_rendersTheTableWithoutAnyPassword() throws Exception {
        List<AppUserResponse> users = new ArrayList<>();
        users.add(createResponse(1L, "admin", Role.ADMIN, true));
        users.add(createResponse(2L, "grace", Role.STAFF, false));
        when(appUserService.getAllUsers()).thenReturn(users);

        mockMvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(view().name("users"))
                .andExpect(content().string(containsString("grace")))
                .andExpect(content().string(containsString("Disabled")))
                .andExpect(content().string(containsString("Add user")));
    }

    @Test
    void addUser_withValidData_createsTheUser() throws Exception {
        when(appUserService.createUser(any(UserRequest.class)))
                .thenReturn(createResponse(2L, "grace", Role.STAFF, true));

        mockMvc.perform(post("/users")
                        .param("username", "Grace")
                        .param("fullName", "Grace Nabirye")
                        .param("role", "STAFF")
                        .param("password", "Pass12345"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/users"))
                .andExpect(flash().attribute("successMessage", "User 'grace' was created"));

        ArgumentCaptor<UserRequest> captor = ArgumentCaptor.forClass(UserRequest.class);
        verify(appUserService).createUser(captor.capture());
        assertEquals(Role.STAFF, captor.getValue().getRole());
        assertEquals("Pass12345", captor.getValue().getPassword());
    }

    @Test
    void addUser_withAWeakPassword_isRejectedBeforeReachingTheService() throws Exception {
        // 8 letters but no digit
        mockMvc.perform(post("/users")
                        .param("username", "grace")
                        .param("fullName", "Grace Nabirye")
                        .param("role", "STAFF")
                        .param("password", "abcdefgh"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("errorMessage"));

        verify(appUserService, never()).createUser(any(UserRequest.class));
    }

    @Test
    void addUser_whenTheUsernameExists_showsTheBackendMessage() throws Exception {
        when(appUserService.createUser(any(UserRequest.class)))
                .thenThrow(new DuplicateResourceException("A user named 'grace' already exists"));

        mockMvc.perform(post("/users")
                        .param("username", "grace")
                        .param("fullName", "Grace Nabirye")
                        .param("role", "STAFF")
                        .param("password", "Pass12345"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("errorMessage", "A user named 'grace' already exists"));
    }

    @Test
    void updateUser_passesTheSignedInAdministratorToTheService() throws Exception {
        mockMvc.perform(post("/users/2/update")
                        .param("fullName", "Grace N.")
                        .param("role", "ADMIN"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/users"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(appUserService).updateUser(eq(2L), any(UserUpdateRequest.class), eq("admin"));
    }

    @Test
    void deactivateUser_whenTheBackendRefuses_showsTheBackendMessage() throws Exception {
        doThrow(new BusinessRuleException("You cannot deactivate your own account"))
                .when(appUserService).deactivateUser(1L, "admin");

        mockMvc.perform(post("/users/1/deactivate"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/users"))
                .andExpect(flash().attribute("errorMessage", "You cannot deactivate your own account"));
    }

    @Test
    void resetPassword_doesNotTrimThePassword() throws Exception {
        // A trailing space belongs to the password: the login form does not trim it either
        mockMvc.perform(post("/users/2/password").param("newPassword", "Secret123 "))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"));

        verify(appUserService).resetPassword(2L, "Secret123 ");
    }

    private AppUserResponse createResponse(long id, String username, Role role, boolean active) {
        AppUser user = new AppUser();
        ReflectionTestUtils.setField(user, "id", id);
        user.setUsername(username);
        user.setFullName("Full " + username);
        user.setRole(role);
        user.setActive(active);
        return new AppUserResponse(user);
    }
}