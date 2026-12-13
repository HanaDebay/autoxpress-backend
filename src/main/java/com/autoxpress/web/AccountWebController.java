package com.autoxpress.web;

import com.autoxpress.dto.ChangePasswordRequest;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.ResourceNotFoundException;
import com.autoxpress.service.AppUserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

// Any signed-in user can change his OWN password here
@Controller
@RequestMapping("/account")
public class AccountWebController {

    private final AppUserService appUserService;

    public AccountWebController(AppUserService appUserService) {
        this.appUserService = appUserService;
    }

    @GetMapping("/password")
    public String showPasswordForm() {
        return "account-password"; // templates/account-password.html
    }

    @PostMapping("/password")
    public String changePassword(@Valid @ModelAttribute ChangePasswordRequest request,
                                 BindingResult bindingResult,
                                 Principal principal,
                                 RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", FormErrors.toMessage(bindingResult));
            return "redirect:/account/password";
        }
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "The new password and its confirmation are different");
            return "redirect:/account/password";
        }

        try {
            // The service checks the current password against the stored hash
            appUserService.changeOwnPassword(
                    principal.getName(), request.getCurrentPassword(), request.getNewPassword());
            redirectAttributes.addFlashAttribute("successMessage", "Your password was changed");
            return "redirect:/dashboard";
        } catch (BusinessRuleException | ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/account/password";
        }
    }
}