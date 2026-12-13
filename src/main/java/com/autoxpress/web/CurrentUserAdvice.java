package com.autoxpress.web;

import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

// Runs before every page controller and adds two values every template can use:
//   ${currentUserName}  the signed-in username (shown in the top bar)
//   ${isAdmin}          true for administrators (templates hide admin-only buttons from staff)
@ControllerAdvice(basePackages = "com.autoxpress.web")
public class CurrentUserAdvice {

    @ModelAttribute
    public void addCurrentUser(Model model) {
        Authentication authentication = CurrentUser.get();
        model.addAttribute("isAdmin", CurrentUser.isAdmin(authentication));
        if (authentication != null) {
            model.addAttribute("currentUserName", authentication.getName());
        }
    }
}