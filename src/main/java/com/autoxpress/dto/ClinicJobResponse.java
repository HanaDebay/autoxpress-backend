package com.autoxpress.dto;

import com.autoxpress.entity.ClinicJob;
import com.autoxpress.entity.ClinicJobService;
import com.autoxpress.entity.ClinicJobStatus;
import com.autoxpress.entity.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ClinicJobResponse {

    private final Long id;
    private final String jobNumber;
    private final Long customerId;
    private final String customerName;
    private final String vehicleRegistration;
    private final String tyreDescription;
    private final String reportedProblem;
    private final ClinicJobStatus status;
    private final LocalDateTime receivedDate;
    private final LocalDateTime completedDate;
    private final BigDecimal totalCharge;
    private final BigDecimal amountPaid;
    private final BigDecimal balance;
    private final PaymentStatus paymentStatus;
    private final List<ClinicJobServiceResponse> services = new ArrayList<>();

    // amountPaid, balance and paymentStatus are calculated by the service
    // from the payments.js; they are not columns of the clinic_jobs table.
    public ClinicJobResponse(ClinicJob job, BigDecimal amountPaid, BigDecimal balance,
                             PaymentStatus paymentStatus) {
        this.id = job.getId();
        this.jobNumber = job.getJobNumber();
        this.customerId = job.getCustomer().getId();
        this.customerName = job.getCustomer().getName();
        this.vehicleRegistration = job.getVehicleRegistration();
        this.tyreDescription = job.getTyreDescription();
        this.reportedProblem = job.getReportedProblem();
        this.status = job.getStatus();
        this.receivedDate = job.getReceivedDate();
        this.completedDate = job.getCompletedDate();
        this.totalCharge = job.getTotalCharge();
        this.amountPaid = amountPaid;
        this.balance = balance;
        this.paymentStatus = paymentStatus;
        for (ClinicJobService line : job.getServices()) {
            this.services.add(new ClinicJobServiceResponse(line));
        }
    }

    public Long getId() { return id; }
    public String getJobNumber() { return jobNumber; }
    public Long getCustomerId() { return customerId; }
    public String getCustomerName() { return customerName; }
    public String getVehicleRegistration() { return vehicleRegistration; }
    public String getTyreDescription() { return tyreDescription; }
    public String getReportedProblem() { return reportedProblem; }
    public ClinicJobStatus getStatus() { return status; }
    public LocalDateTime getReceivedDate() { return receivedDate; }
    public LocalDateTime getCompletedDate() { return completedDate; }
    public BigDecimal getTotalCharge() { return totalCharge; }
    public BigDecimal getAmountPaid() { return amountPaid; }
    public BigDecimal getBalance() { return balance; }
    public PaymentStatus getPaymentStatus() { return paymentStatus; }
    public List<ClinicJobServiceResponse> getServices() { return services; }
}