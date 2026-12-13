package com.autoxpress.web;

import com.autoxpress.dto.ClinicJobRequest;
import com.autoxpress.dto.ClinicJobResponse;
import com.autoxpress.dto.ClinicJobServiceRequest;
import com.autoxpress.dto.ClinicPaymentRequest;
import com.autoxpress.dto.ClinicPaymentResponse;
import com.autoxpress.dto.ClinicStatusRequest;
import com.autoxpress.entity.ClinicJobStatus;
import com.autoxpress.entity.PaymentMethod;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.ResourceNotFoundException;
import com.autoxpress.service.ClinicCatalogueService;
import com.autoxpress.service.ClinicManagementService;
import com.autoxpress.service.ClinicPaymentService;
import com.autoxpress.service.CustomerService;
import com.autoxpress.service.ReportService;
import jakarta.validation.Valid;
import org.springframework.dao.ConcurrencyFailureException;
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

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

// Tire clinic jobs. The rules (allowed status moves, completing needs a service,
// collecting needs full payment, no overpayment) live in the services, not here.
@Controller
@RequestMapping("/clinic")
public class ClinicWebController {

    private static final String CONCURRENCY_MESSAGE =
            "This job was changed by someone else at the same moment. "
                    + "Nothing was saved, please check the job and try again.";

    private final ClinicManagementService clinicManagementService;
    private final ClinicPaymentService clinicPaymentService;
    private final ClinicCatalogueService clinicCatalogueService;
    private final CustomerService customerService;
    private final ReportService reportService;

    public ClinicWebController(ClinicManagementService clinicManagementService,
                               ClinicPaymentService clinicPaymentService,
                               ClinicCatalogueService clinicCatalogueService,
                               CustomerService customerService,
                               ReportService reportService) {
        this.clinicManagementService = clinicManagementService;
        this.clinicPaymentService = clinicPaymentService;
        this.clinicCatalogueService = clinicCatalogueService;
        this.customerService = customerService;
        this.reportService = reportService;
    }

    // GET /clinic   or   /clinic?vehicle=UBA&status=IN_PROGRESS&customerId=2
    @GetMapping
    public String showJobs(@RequestParam(required = false) String vehicle,
                           @RequestParam(required = false) ClinicJobStatus status,
                           @RequestParam(required = false) Long customerId,
                           Model model) {
        // The number plate search (an empty search returns every job), then the other filters
        List<ClinicJobResponse> jobs = new ArrayList<>();
        for (ClinicJobResponse job : clinicManagementService.searchByVehicle(vehicle)) {
            boolean statusMatches = (status == null || job.getStatus() == status);
            boolean customerMatches = (customerId == null || customerId.equals(job.getCustomerId()));
            if (statusMatches && customerMatches) {
                jobs.add(job);
            }
        }

        model.addAttribute("jobs", jobs);
        // The cards use the same figures as /api/reports/clinic
        model.addAttribute("report", reportService.getClinicReport());
        model.addAttribute("statuses", ClinicJobStatus.values());
        model.addAttribute("vehicle", vehicle);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedCustomerId", customerId);
        // For the filter and for the "New job" form
        model.addAttribute("customers", customerService.getAllCustomers());
        model.addAttribute("services", clinicCatalogueService.getAllServices());
        return "clinic"; // templates/clinic.html
    }

    // POST /clinic/jobs   (the "New job" form)
    // Spring builds request.getServices() from the fields services[0].clinicServiceId, ...
    @PostMapping("/jobs")
    public String registerJob(@Valid @ModelAttribute ClinicJobRequest request,
                              BindingResult bindingResult,
                              RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", FormErrors.toMessage(bindingResult));
            return "redirect:/clinic";
        }

        try {
            ClinicJobResponse saved = clinicManagementService.createJob(request);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Job " + saved.getJobNumber() + " was registered");
            // Go straight to the new job
            return "redirect:/clinic/jobs/" + saved.getId();
        } catch (ResourceNotFoundException | BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/clinic";
    }

    // GET /clinic/jobs/8   (the job page)
    @GetMapping("/jobs/{id}")
    public String showJob(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        try {
            ClinicJobResponse job = clinicManagementService.getJobById(id);

            // The statuses this job may move to next (the rules live in ClinicJobStatus)
            List<ClinicJobStatus> nextStatuses = new ArrayList<>();
            for (ClinicJobStatus possibleStatus : ClinicJobStatus.values()) {
                if (job.getStatus().canChangeTo(possibleStatus)) {
                    nextStatuses.add(possibleStatus);
                }
            }

            // Services can be changed only while the job is open; payments need a balance
            boolean canChangeServices = job.getStatus().allowsServiceChanges();
            boolean canPay = job.getStatus() != ClinicJobStatus.CANCELLED
                    && job.getBalance().compareTo(BigDecimal.ZERO) > 0;

            model.addAttribute("job", job);
            model.addAttribute("customer", customerService.getCustomerById(job.getCustomerId()));
            model.addAttribute("payments", clinicPaymentService.getPaymentsByJob(id));
            model.addAttribute("services", clinicCatalogueService.getAllServices());
            model.addAttribute("nextStatuses", nextStatuses);
            model.addAttribute("canChangeServices", canChangeServices);
            model.addAttribute("canPay", canPay);
            model.addAttribute("paymentMethods", PaymentMethod.values());
            return "clinic-job"; // templates/clinic-job.html
        } catch (ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/clinic";
        }
    }

    // POST /clinic/jobs/8/status   (one button for each allowed next status)
    @PostMapping("/jobs/{id}/status")
    public String changeStatus(@PathVariable Long id,
                               @Valid @ModelAttribute ClinicStatusRequest request,
                               BindingResult bindingResult,
                               RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", FormErrors.toMessage(bindingResult));
            return backToJob(id);
        }

        try {
            clinicManagementService.changeStatus(id, request.getStatus());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Job status changed to " + readable(request.getStatus()));
        } catch (ResourceNotFoundException | BusinessRuleException ex) {
            // e.g. "The tyre cannot be collected until the job is fully paid. Outstanding balance: 20000.00"
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (ConcurrencyFailureException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", CONCURRENCY_MESSAGE);
        }
        return backToJob(id);
    }

    // POST /clinic/jobs/8/services   (the "Add a service" form)
    @PostMapping("/jobs/{id}/services")
    public String addService(@PathVariable Long id,
                             @Valid @ModelAttribute ClinicJobServiceRequest request,
                             BindingResult bindingResult,
                             RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", FormErrors.toMessage(bindingResult));
            return backToJob(id);
        }

        try {
            clinicManagementService.addService(id, request);
            redirectAttributes.addFlashAttribute("successMessage", "Service was added to the job");
        } catch (ResourceNotFoundException | BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (ConcurrencyFailureException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", CONCURRENCY_MESSAGE);
        }
        return backToJob(id);
    }

    // POST /clinic/jobs/8/services/12/remove
    @PostMapping("/jobs/{id}/services/{jobServiceId}/remove")
    public String removeService(@PathVariable Long id,
                                @PathVariable Long jobServiceId,
                                RedirectAttributes redirectAttributes) {
        try {
            clinicManagementService.removeService(id, jobServiceId);
            redirectAttributes.addFlashAttribute("successMessage", "Service was removed from the job");
        } catch (ResourceNotFoundException | BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (ConcurrencyFailureException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", CONCURRENCY_MESSAGE);
        }
        return backToJob(id);
    }

    // POST /clinic/jobs/8/payments   (the "Record a payment" form)
    @PostMapping("/jobs/{id}/payments")
    public String recordPayment(@PathVariable Long id,
                                @Valid @ModelAttribute ClinicPaymentRequest request,
                                BindingResult bindingResult,
                                RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", FormErrors.toMessage(bindingResult));
            return backToJob(id);
        }

        // The job comes from the address, not from the form,
        // so the form cannot be used to pay a different job
        request.setClinicJobId(id);

        try {
            ClinicPaymentResponse saved = clinicPaymentService.recordPayment(request);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Payment of UGX " + MoneyText.format(saved.getAmountPaid())
                            + " was recorded for job " + saved.getJobNumber());
        } catch (ResourceNotFoundException | BusinessRuleException ex) {
            // e.g. "Payment of 90000 is more than the outstanding balance of 35000.00 on job ..."
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (ConcurrencyFailureException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", CONCURRENCY_MESSAGE);
        }
        return backToJob(id);
    }

    private String backToJob(Long id) {
        return "redirect:/clinic/jobs/" + id;
    }

    // IN_PROGRESS becomes "In progress"
    private String readable(ClinicJobStatus status) {
        String text = status.name().replace("_", " ").toLowerCase();
        return text.substring(0, 1).toUpperCase() + text.substring(1);
    }
}