package com.autoxpress.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.stereotype.Controller;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Spring Boot's own error handling is not part of this slice test, so these tests check the part
// that is OURS: the two error templates. A small test controller renders them with the same
// "status" value that Spring Boot passes to them in the real application.
@Import({com.autoxpress.TestSecurityConfig.class, ErrorPagesTest.RenderErrorController.class})
@WebMvcTest(ErrorPagesTest.RenderErrorController.class)
class ErrorPagesTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void notFound_showsAFriendlyPage() throws Exception {
        mockMvc.perform(get("/test-error/4xx").param("status", "404"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Page not found")))
                .andExpect(content().string(containsString("404")));
    }

    @Test
    void forbidden_explainsThatThePermissionIsMissing() throws Exception {
        mockMvc.perform(get("/test-error/4xx").param("status", "403"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("You do not have permission")));
    }

    @Test
    void otherClientErrors_showAGenericPage() throws Exception {
        mockMvc.perform(get("/test-error/4xx").param("status", "400"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("could not be processed")));
    }

    @Test
    void serverError_showsAGenericPageWithoutTechnicalDetails() throws Exception {
        mockMvc.perform(get("/test-error/5xx").param("status", "500"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Something went wrong")))
                .andExpect(content().string(not(containsString("secret SQL detail"))));
    }

    // A test-only controller: it renders the real templates, nothing else
    @Controller
    static class RenderErrorController {

        @GetMapping("/test-error/4xx")
        public String show4xx(@RequestParam int status, Model model) {
            model.addAttribute("status", status);
            // A message that must NEVER appear in the page
            model.addAttribute("message", "secret SQL detail");
            return "error/4xx";
        }

        @GetMapping("/test-error/5xx")
        public String show5xx(@RequestParam int status, Model model) {
            model.addAttribute("status", status);
            model.addAttribute("message", "secret SQL detail");
            return "error/5xx";
        }
    }
}