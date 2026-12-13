package com.autoxpress.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

// Shows the login page. Spring Security itself handles the POST to /login.
@Controller
public class LoginWebController {

    @GetMapping("/login")
    public String showLogin() {
        // Someone who is already signed in does not need the login page
        if (CurrentUser.get() != null) {
            return "redirect:/dashboard";
        }
        return "login"; // templates/login.html
    }
}