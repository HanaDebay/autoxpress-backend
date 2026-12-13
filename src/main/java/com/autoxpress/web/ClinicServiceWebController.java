package com.autoxpress.web;

import com.autoxpress.dto.ClinicServiceRequest;
import com.autoxpress.dto.ClinicServiceResponse;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.DuplicateResourceException;
import com.autoxpress.exception.ResourceNotFoundException;
import com.autoxpress.service.ClinicCatalogueService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

// The clinic's price list: the services offered and their standard charges
@Controller
@RequestMapping("/clinic/services")
public class ClinicServiceWebController {

    private final ClinicCatalogueService clinicCatalogueService;

    public ClinicServiceWebController(ClinicCatalogueService clinicCatalogueService) {
        this.clinicCatalogueService = clinicCatalogueService;
    }

    // GET /clinic/services   or   /clinic/services?search=wheel
    @GetMapping
    public String showServices(@RequestParam(required = false) String search, Model model) {
        List<ClinicServiceResponse> services = clinicCatalogueService.searchServices(search);

        model.addAttribute("services", services);
        model.addAttribute("search", search);
        return "clinic-services"; // templates/clinic-services.html
    }

    @PostMapping
    public String addService(@Valid @ModelAttribute ClinicServiceRequest request,
                             BindingResult bindingResult,
                             RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", FormErrors.toMessage(bindingResult));
            return "redirect:/clinic/services";
        }

        try {
            ClinicServiceResponse saved = clinicCatalogueService.createService(request);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Service '" + saved.getName() + "' was added to the price list");
        } catch (DuplicateResourceException | ResourceNotFoundException | BusinessRuleException ex) {
            // e.g. "A clinic service named 'Puncture repair' already exists"
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/clinic/services";
    }

    @PostMapping("/{id}/update")
    public String updateService(@PathVariable Long id,
                                @Valid @ModelAttribute ClinicServiceRequest request,
                                BindingResult bindingResult,
                                RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", FormErrors.toMessage(bindingResult));
            return "redirect:/clinic/services";
        }

        try {
            // A new standard charge does not change old jobs: each job line keeps its own copy
            ClinicServiceResponse saved = clinicCatalogueService.updateService(id, request);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Service '" + saved.getName() + "' was updated");
        } catch (DuplicateResourceException | ResourceNotFoundException | BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/clinic/services";
    }

    @PostMapping("/{id}/delete")
    public String deleteService(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            clinicCatalogueService.deleteService(id);
            redirectAttributes.addFlashAttribute("successMessage", "Service was deleted");
        } catch (ResourceNotFoundException | BusinessRuleException ex) {
            // e.g. "Clinic service cannot be deleted because it has been used on clinic jobs"
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/clinic/services";
    }
}