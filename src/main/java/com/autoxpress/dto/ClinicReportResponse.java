package com.autoxpress.dto;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

public class ClinicReportResponse {

    private long totalJobs;
    // e.g. { "RECEIVED": 2, "IN_PROGRESS": 1, "COMPLETED": 0, "COLLECTED": 9, "CANCELLED": 1 }
    private Map<String, Long> jobsByStatus = new LinkedHashMap<>();
    // Charges on all jobs except cancelled ones
    private BigDecimal totalBilled;
    // Money actually received (this is the clinic "revenue")
    private BigDecimal revenueReceived;
    // totalBilled minus revenueReceived: what customers still owe the clinic
    private BigDecimal outstandingBalance;

    public ClinicReportResponse() { }

    public long getTotalJobs() { return totalJobs; }
    public void setTotalJobs(long totalJobs) { this.totalJobs = totalJobs; }
    public Map<String, Long> getJobsByStatus() { return jobsByStatus; }
    public void setJobsByStatus(Map<String, Long> jobsByStatus) { this.jobsByStatus = jobsByStatus; }
    public BigDecimal getTotalBilled() { return totalBilled; }
    public void setTotalBilled(BigDecimal totalBilled) { this.totalBilled = totalBilled; }
    public BigDecimal getRevenueReceived() { return revenueReceived; }
    public void setRevenueReceived(BigDecimal revenueReceived) { this.revenueReceived = revenueReceived; }
    public BigDecimal getOutstandingBalance() { return outstandingBalance; }
    public void setOutstandingBalance(BigDecimal outstandingBalance) { this.outstandingBalance = outstandingBalance; }
}