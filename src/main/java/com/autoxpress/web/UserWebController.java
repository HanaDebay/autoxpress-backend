package com.autoxpress.web;

import com.autoxpress.dto.ResetPasswordRequest;
import com.autoxpress.dto.UserRequest;
import com.autoxpress.dto.UserUpdateRequest;
import com.autoxpress.entity.Role;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.DuplicateResourceException;
import com.autoxpress.exception.ResourceNotFoundException;
import com.autoxpress.service.AppUserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

// Administrators only (SecurityConfig). Every handler takes RedirectAttributes: on a redirect,
// Spring then uses it instead of the normal model, so a typed password can never end up in the address.
@Controller
@RequestMapping("/users")
public class UserWebController {

    private final AppUserService appUserService;

    public UserWebController(AppUserService appUserService) {
        this.appUserService = appUserService;
    }

    // GET /users
    @GetMapping
    public String showUsers(Model model) {
        model.addAttribute("users", appUserService.getAllUsers());
        model.addAttribute("roles", Role.values());
        return "users"; // templates/users.html
    }

    // POST /users   (the "Add user" form)
    @PostMapping
    public String addUser(@Valid @ModelAttribute UserRequest request,
                          BindingResult bindingResult,
                          RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", FormErrors.toMessage(bindingResult));
            return "redirect:/users";
        }

        try {
            appUserService.createUser(request);
            redirectAttributes.addFlashAttribute("successMessage",
                    "User '" + request.getUsername().trim().toLowerCase() + "' was created");
        } catch (DuplicateResourceException | BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/users";
    }

    // POST /users/2/update   (the "Edit user" form: name and role)
    @PostMapping("/{id}/update")
    public String updateUser(@PathVariable Long id,
                             @Valid @ModelAttribute UserUpdateRequest request,
                             BindingResult bindingResult,
                             Principal principal,
                             RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", FormErrors.toMessage(bindingResult));
            return "redirect:/users";
        }

        try {
            // principal.getName() is the administrator who is signed in
            appUserService.updateUser(id, request, principal.getName());
            redirectAttributes.addFlashAttribute("successMessage", "User was updated");
        } catch (ResourceNotFoundException | BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/users";
    }

    @PostMapping("/{id}/deactivate")
    public String deactivateUser(@PathVariable Long id,
                                 Principal principal,
                                 RedirectAttributes redirectAttributes) {
        try {
            appUserService.deactivateUser(id, principal.getName());
            redirectAttributes.addFlashAttribute("successMessage",
                    "User was deactivated and can no longer sign in");
        } catch (ResourceNotFoundException | BusinessRuleException ex) {
            // e.g. "You cannot deactivate your own account"
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/users";
    }

    @PostMapping("/{id}/activate")
    public String activateUser(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            appUserService.activateUser(id);
            redirectAttributes.addFlashAttribute("successMessage", "User was activated");
        } catch (ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/users";
    }

    // POST /users/2/password   (the "Reset password" form)
    @PostMapping("/{id}/password")
    public String resetPassword(@PathVariable Long id,
                                @Valid @ModelAttribute ResetPasswordRequest request,
                                BindingResult bindingResult,
                                RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", FormErrors.toMessage(bindingResult));
            return "redirect:/users";
        }

        try {
            appUserService.resetPassword(id, request.getNewPassword());
            redirectAttributes.addFlashAttribute("successMessage",
                    "The password was reset. Give the new password to the user.");
        } catch (ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/users";
    }
}