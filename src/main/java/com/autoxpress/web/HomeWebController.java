package com.autoxpress.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

// The PUBLIC home page. It shows no business data: only what the company does and where it is.
// The contact details come from application.properties, so they can be filled in without editing HTML.
@Controller
public class HomeWebController {

    private final String contactPhone;
    private final String contactEmail;
    private final String openingHours;

    public HomeWebController(@Value("${autoxpress.contact.phone:}") String contactPhone,
                             @Value("${autoxpress.contact.email:}") String contactEmail,
                             @Value("${autoxpress.contact.hours:}") String openingHours) {
        this.contactPhone = contactPhone;
        this.contactEmail = contactEmail;
        this.openingHours = openingHours;
    }

    // Opens http://localhost:8080/
    @GetMapping("/")
    public String showHome(Model model) {
        model.addAttribute("contactPhone", contactPhone);
        model.addAttribute("contactEmail", contactEmail);
        model.addAttribute("openingHours", openingHours);
        return "home"; // templates/home.html
    }
}