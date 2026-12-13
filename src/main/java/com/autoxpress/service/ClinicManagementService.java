package com.autoxpress.service;

import com.autoxpress.dto.ClinicJobRequest;
import com.autoxpress.dto.ClinicJobResponse;
import com.autoxpress.dto.ClinicJobServiceRequest;
import com.autoxpress.entity.ClinicJob;
import com.autoxpress.entity.ClinicJobService;
import com.autoxpress.entity.ClinicJobStatus;
import com.autoxpress.entity.ClinicService;
import com.autoxpress.entity.Customer;
import com.autoxpress.entity.PaymentStatus;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.ResourceNotFoundException;
import com.autoxpress.repository.ClinicJobRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

// Clinic jobs, the services performed on them, and status changes.
// (Named "Management" to avoid confusion with the ClinicJobService ENTITY.)
@Service
@Transactional(readOnly = true)
public class ClinicManagementService {

    private final ClinicJobRepository clinicJobRepository;
    private final CustomerService customerService;
    private final ClinicCatalogueService clinicCatalogueService;
    private final ClinicPaymentService clinicPaymentService;

    public ClinicManagementService(ClinicJobRepository clinicJobRepository,
                                   CustomerService customerService,
                                   ClinicCatalogueService clinicCatalogueService,
                                   ClinicPaymentService clinicPaymentService) {
        this.clinicJobRepository = clinicJobRepository;
        this.customerService = customerService;
        this.clinicCatalogueService = clinicCatalogueService;
        this.clinicPaymentService = clinicPaymentService;
    }

    // ---------- Job history ----------

    // Newest first
    public List<ClinicJobResponse> getAllJobs() {
        return toResponseList(clinicJobRepository.findAllByOrderByReceivedDateDesc());
    }

    public ClinicJobResponse getJobById(Long id) {
        return buildResponse(findJobOrThrow(id));
    }

    public ClinicJobResponse getJobByNumber(String jobNumber) {
        ClinicJob job = clinicJobRepository.findByJobNumber(jobNumber)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Clinic job with number " + jobNumber + " was not found"));
        return buildResponse(job);
    }

    public List<ClinicJobResponse> getJobsByStatus(ClinicJobStatus status) {
        return toResponseList(clinicJobRepository.findByStatusOrderByReceivedDateDesc(status));
    }

    public List<ClinicJobResponse> getJobsByCustomer(Long customerId) {
        customerService.findCustomerOrThrow(customerId); // 404 if the customer does not exist
        return toResponseList(clinicJobRepository.findByCustomerIdOrderByReceivedDateDesc(customerId));
    }

    // Search by (part of) the number plate. An empty keyword returns every job.
    public List<ClinicJobResponse> searchByVehicle(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return getAllJobs();
        }
        return toResponseList(
                clinicJobRepository.findByVehicleRegistrationContainingIgnoreCase(keyword.trim()));
    }

    // ---------- Dashboard figures ----------

    public long getTotalJobCount() {
        return clinicJobRepository.count();
    }

    public long getJobCountByStatus(ClinicJobStatus status) {
        return clinicJobRepository.countByStatus(status);
    }

    // Total BILLED for all jobs except cancelled ones.
    // Not the same as revenue: revenue (ClinicPaymentService) is money actually received.
    public BigDecimal getTotalBilled() {
        BigDecimal total = clinicJobRepository.sumTotalChargeExcludingStatus(ClinicJobStatus.CANCELLED);
        if (total == null) {
            return BigDecimal.ZERO;
        }
        return total;
    }

    // ---------- Registering and changing jobs ----------

    @Transactional
    public ClinicJobResponse createJob(ClinicJobRequest request) {
        Customer customer = customerService.findCustomerOrThrow(request.getCustomerId());

        ClinicJob job = new ClinicJob();
        job.setJobNumber(generateJobNumber());
        job.setCustomer(customer);
        job.setVehicleRegistration(cleanVehicleRegistration(request.getVehicleRegistration()));
        job.setTyreDescription(request.getTyreDescription().trim());
        job.setReportedProblem(request.getReportedProblem().trim());
        // The ClinicJob entity starts every new job as RECEIVED, with today's date

        // Services may already be known at registration; they can also be added later
        if (request.getServices() != null) {
            for (ClinicJobServiceRequest lineRequest : request.getServices()) {
                job.addService(buildServiceLine(lineRequest));
            }
        }
        job.setTotalCharge(calculateTotalCharge(job));

        // saveAndFlush sends the inserts to MySQL right now, so every new row has its id
        // before we build the response
        ClinicJob savedJob = clinicJobRepository.saveAndFlush(job);
        return buildResponse(savedJob);
    }

    // Records one more service performed on a job
    @Transactional
    public ClinicJobResponse addService(Long jobId, ClinicJobServiceRequest lineRequest) {
        ClinicJob job = findJobForUpdateOrThrow(jobId);
        checkServicesCanChange(job);

        job.addService(buildServiceLine(lineRequest));
        job.setTotalCharge(calculateTotalCharge(job));

        ClinicJob savedJob = clinicJobRepository.saveAndFlush(job);
        return buildResponse(savedJob);
    }

    // Removes a service line (for example one added by mistake)
    @Transactional
    public ClinicJobResponse removeService(Long jobId, Long jobServiceId) {
        ClinicJob job = findJobForUpdateOrThrow(jobId);
        checkServicesCanChange(job);

        // Find the line first, remove it after the loop (never remove while looping)
        ClinicJobService lineToRemove = null;
        for (ClinicJobService line : job.getServices()) {
            if (jobServiceId.equals(line.getId())) {
                lineToRemove = line;
            }
        }
        if (lineToRemove == null) {
            throw new ResourceNotFoundException("Service line", jobServiceId);
        }

        // Business rule: the new total must not drop below what the customer already paid
        BigDecimal newTotal = job.getTotalCharge().subtract(lineToRemove.getLineTotal());
        BigDecimal alreadyPaid = clinicPaymentService.getAmountPaid(jobId);
        if (alreadyPaid.compareTo(newTotal) > 0) {
            throw new BusinessRuleException("This service cannot be removed because the customer "
                    + "has already paid " + alreadyPaid + ", more than the new total of " + newTotal);
        }

        // orphanRemoval = true on ClinicJob.services deletes the removed line from the database
        job.getServices().remove(lineToRemove);
        job.setTotalCharge(calculateTotalCharge(job));

        ClinicJob savedJob = clinicJobRepository.saveAndFlush(job);
        return buildResponse(savedJob);
    }

    @Transactional
    public ClinicJobResponse changeStatus(Long jobId, ClinicJobStatus newStatus) {
        ClinicJob job = findJobForUpdateOrThrow(jobId);
        ClinicJobStatus currentStatus = job.getStatus();

        if (!currentStatus.canChangeTo(newStatus)) {
            throw new BusinessRuleException(
                    "A job cannot move from " + currentStatus + " to " + newStatus);
        }

        if (newStatus == ClinicJobStatus.COMPLETED) {
            if (job.getServices().isEmpty()) {
                throw new BusinessRuleException(
                        "A job cannot be completed before at least one service is recorded");
            }
            job.setCompletedDate(LocalDateTime.now());
        }

        if (newStatus == ClinicJobStatus.COLLECTED) {
            BigDecimal paid = clinicPaymentService.getAmountPaid(jobId);
            if (paid.compareTo(job.getTotalCharge()) < 0) {
                throw new BusinessRuleException("The tyre cannot be collected until the job is "
                        + "fully paid. Outstanding balance: " + job.getTotalCharge().subtract(paid));
            }
        }

        if (newStatus == ClinicJobStatus.CANCELLED) {
            BigDecimal paid = clinicPaymentService.getAmountPaid(jobId);
            if (paid.compareTo(BigDecimal.ZERO) > 0) {
                throw new BusinessRuleException(
                        "A job with payments.js cannot be cancelled (refunds are not supported yet)");
            }
        }

        job.setStatus(newStatus);
        ClinicJob savedJob = clinicJobRepository.saveAndFlush(job);
        return buildResponse(savedJob);
    }

    // ---------- Helpers ----------

    // Plain read: used by the GET methods
    private ClinicJob findJobOrThrow(Long id) {
        return clinicJobRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Clinic job", id));
    }

    // Locked read: used by every method that changes a job
    private ClinicJob findJobForUpdateOrThrow(Long id) {
        return clinicJobRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Clinic job", id));
    }

    private void checkServicesCanChange(ClinicJob job) {
        if (!job.getStatus().allowsServiceChanges()) {
            throw new BusinessRuleException("Services cannot be changed on a job that is "
                    + job.getStatus());
        }
    }

    // Builds one bill line. Without a charge in the request, the catalogue's standard charge is used.
    private ClinicJobService buildServiceLine(ClinicJobServiceRequest lineRequest) {
        ClinicService catalogueService =
                clinicCatalogueService.findServiceOrThrow(lineRequest.getClinicServiceId());

        BigDecimal charge = lineRequest.getCharge();
        if (charge == null) {
            charge = catalogueService.getStandardCharge();
        }

        ClinicJobService line = new ClinicJobService();
        line.setClinicService(catalogueService);
        line.setQuantity(lineRequest.getQuantity());
        line.setCharge(charge);
        // line total = charge x quantity
        line.setLineTotal(charge.multiply(BigDecimal.valueOf(lineRequest.getQuantity())));
        return line;
    }

    // Always recalculated from the lines, never adjusted by hand
    private BigDecimal calculateTotalCharge(ClinicJob job) {
        BigDecimal total = BigDecimal.ZERO;
        for (ClinicJobService line : job.getServices()) {
            total = total.add(line.getLineTotal());
        }
        return total;
    }

    // Number plates are stored in capitals; a blank value is stored as null
    private String cleanVehicleRegistration(String vehicleRegistration) {
        if (vehicleRegistration == null || vehicleRegistration.isBlank()) {
            return null;
        }
        return vehicleRegistration.trim().toUpperCase();
    }

    // Builds numbers like JOB-20261204-0001: today's date, then a running count for that day.
    // The unique constraint on jobNumber is the safety net for simultaneous registrations.
    private String generateJobNumber() {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String prefix = "JOB-" + datePart + "-";
        long jobsToday = clinicJobRepository.countByJobNumberStartingWith(prefix);
        return prefix + String.format("%04d", jobsToday + 1);
    }

    // Adds the calculated payment information to a job.
    // The payment query runs BEFORE the response is built, so the job is fully loaded first.
    private ClinicJobResponse buildResponse(ClinicJob job) {
        BigDecimal amountPaid = clinicPaymentService.getAmountPaid(job.getId());
        BigDecimal balance = job.getTotalCharge().subtract(amountPaid);
        PaymentStatus paymentStatus = PaymentStatus.calculate(job.getTotalCharge(), amountPaid);
        return new ClinicJobResponse(job, amountPaid, balance, paymentStatus);
    }

    private List<ClinicJobResponse> toResponseList(List<ClinicJob> jobs) {
        List<ClinicJobResponse> responses = new ArrayList<>();
        for (ClinicJob job : jobs) {
            responses.add(buildResponse(job));
        }
        return responses;
    }
}