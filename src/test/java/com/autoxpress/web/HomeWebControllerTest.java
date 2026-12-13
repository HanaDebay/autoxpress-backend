package com.autoxpress.web;

import com.autoxpress.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

// Uses the REAL SecurityConfig: the home page must be open to everybody.
// Only the phone number is configured here, so the other contact details must stay hidden.
@WebMvcTest(value = HomeWebController.class, properties = "autoxpress.contact.phone=+256 700 123 456")
@Import(SecurityConfig.class)
class HomeWebControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void anonymousVisitor_seesTheHomePageWithALoginButton() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("home"))
                .andExpect(content().string(containsString("AutoXpress Uganda Limited")))
                .andExpect(content().string(containsString("Kisenyi")))
                .andExpect(content().string(containsString("Staff login")))
                .andExpect(content().string(not(containsString("Open dashboard"))));
    }

    @Test
    @WithMockUser
    void signedInUser_seesAButtonToTheDashboardInsteadOfTheLogin() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Open dashboard")))
                .andExpect(content().string(not(containsString("Staff login"))));
    }

    @Test
    void contactDetails_areShownOnlyWhenTheyAreConfigured() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("+256 700 123 456")))
                .andExpect(content().string(not(containsString("Opening hours"))));
    }
}