package com.autoxpress.web;

import com.autoxpress.TestSecurityConfig;
import com.autoxpress.dto.ClinicJobRequest;
import com.autoxpress.dto.ClinicJobResponse;
import com.autoxpress.dto.ClinicPaymentRequest;
import com.autoxpress.dto.ClinicPaymentResponse;
import com.autoxpress.dto.ClinicReportResponse;
import com.autoxpress.dto.ClinicServiceResponse;
import com.autoxpress.dto.CustomerResponse;
import com.autoxpress.entity.ClinicJob;
import com.autoxpress.entity.ClinicJobService;
import com.autoxpress.entity.ClinicJobStatus;
import com.autoxpress.entity.ClinicPayment;
import com.autoxpress.entity.ClinicService;
import com.autoxpress.entity.Customer;
import com.autoxpress.entity.CustomerType;
import com.autoxpress.entity.PaymentMethod;
import com.autoxpress.entity.PaymentStatus;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.ResourceNotFoundException;
import com.autoxpress.service.ClinicCatalogueService;
import com.autoxpress.service.ClinicManagementService;
import com.autoxpress.service.ClinicPaymentService;
import com.autoxpress.service.CustomerService;
import com.autoxpress.service.ReportService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(ClinicWebController.class)
@Import(TestSecurityConfig.class)
class ClinicWebControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ClinicManagementService clinicManagementService;

    @MockitoBean
    private ClinicPaymentService clinicPaymentService;

    @MockitoBean
    private ClinicCatalogueService clinicCatalogueService;

    @MockitoBean
    private CustomerService customerService;

    @MockitoBean
    private ReportService reportService;

    @Test
    void showJobs_rendersTheCardsAndTheJobTable() throws Exception {
        List<ClinicJobResponse> jobs = new ArrayList<>();
        jobs.add(createJobResponse(8L, "JOB-20261209-0001", ClinicJobStatus.IN_PROGRESS, "55000.00", "20000.00"));
        when(clinicManagementService.searchByVehicle(null)).thenReturn(jobs);
        when(reportService.getClinicReport()).thenReturn(createReport());

        mockMvc.perform(get("/clinic"))
                .andExpect(status().isOk())
                .andExpect(view().name("clinic"))
                .andExpect(content().string(containsString("JOB-20261209-0001")))
                .andExpect(content().string(containsString("UBA 123X")))
                .andExpect(content().string(containsString("Mukasa Auto Garage")))
                .andExpect(content().string(containsString("35,000")))
                // a figure from the report cards
                .andExpect(content().string(containsString("139,000")));
    }

    @Test
    void showJobs_withAStatusFilter_keepsOnlyThatStatus() throws Exception {
        List<ClinicJobResponse> jobs = new ArrayList<>();
        jobs.add(createJobResponse(8L, "JOB-20261209-0001", ClinicJobStatus.IN_PROGRESS, "55000.00", "20000.00"));
        jobs.add(createJobResponse(9L, "JOB-20261125-0001", ClinicJobStatus.COLLECTED, "20000.00", "20000.00"));
        when(clinicManagementService.searchByVehicle(null)).thenReturn(jobs);
        when(reportService.getClinicReport()).thenReturn(createReport());

        mockMvc.perform(get("/clinic").param("status", "COLLECTED"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("JOB-20261125-0001")))
                .andExpect(content().string(not(containsString("JOB-20261209-0001"))));
    }

    @Test
    void registerJob_buildsTheServiceListFromTheIndexedFields() throws Exception {
        when(clinicManagementService.createJob(any(ClinicJobRequest.class)))
                .thenReturn(createJobResponse(8L, "JOB-20261209-0001", ClinicJobStatus.RECEIVED, "55000.00", "0.00"));

        mockMvc.perform(post("/clinic/jobs")
                        .param("customerId", "1")
                        .param("vehicleRegistration", "uba 123x")
                        .param("tyreDescription", "Front left 205/55R16")
                        .param("reportedProblem", "Slow puncture")
                        .param("services[0].clinicServiceId", "1")
                        .param("services[0].quantity", "1")
                        .param("services[0].charge", "")
                        .param("services[1].clinicServiceId", "2")
                        .param("services[1].quantity", "4")
                        .param("services[1].charge", "10000"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clinic/jobs/8"))
                .andExpect(flash().attributeExists("successMessage"));

        ArgumentCaptor<ClinicJobRequest> captor = ArgumentCaptor.forClass(ClinicJobRequest.class);
        verify(clinicManagementService).createJob(captor.capture());
        ClinicJobRequest request = captor.getValue();

        assertEquals(1L, request.getCustomerId());
        assertEquals(2, request.getServices().size());
        assertEquals(1L, request.getServices().get(0).getClinicServiceId());
        // An empty charge box becomes "no charge", so the standard charge will be used
        assertNull(request.getServices().get(0).getCharge());
        assertEquals(4, request.getServices().get(1).getQuantity());
        assertEquals(0, new BigDecimal("10000").compareTo(request.getServices().get(1).getCharge()));
    }

    @Test
    void registerJob_withoutAProblem_isRejectedBeforeReachingTheService() throws Exception {
        mockMvc.perform(post("/clinic/jobs")
                        .param("customerId", "1")
                        .param("tyreDescription", "Front left 205/55R16"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clinic"))
                .andExpect(flash().attributeExists("errorMessage"));

        verify(clinicManagementService, never()).createJob(any(ClinicJobRequest.class));
    }

    @Test
    void showJob_inProgress_offersTheAllowedNextStatusesAndThePaymentForm() throws Exception {
        stubJobPage(createJobResponse(8L, "JOB-20261209-0001", ClinicJobStatus.IN_PROGRESS, "55000.00", "20000.00"));

        mockMvc.perform(get("/clinic/jobs/8"))
                .andExpect(status().isOk())
                .andExpect(view().name("clinic-job"))
                .andExpect(content().string(containsString("JOB-20261209-0001")))
                .andExpect(content().string(containsString("Mukasa Auto Garage")))
                .andExpect(content().string(containsString("Puncture repair")))
                .andExpect(content().string(containsString("Mark completed")))
                .andExpect(content().string(containsString("Cancel job")))
                .andExpect(content().string(not(containsString("Mark collected"))))
                .andExpect(content().string(containsString("Record payment")))
                .andExpect(content().string(containsString("RCPT-0200")));
    }

    @Test
    void showJob_collected_isClosedAndOffersNoActions() throws Exception {
        stubJobPage(createJobResponse(9L, "JOB-20261125-0001", ClinicJobStatus.COLLECTED, "20000.00", "20000.00"));
        when(clinicManagementService.getJobById(9L))
                .thenReturn(createJobResponse(9L, "JOB-20261125-0001", ClinicJobStatus.COLLECTED, "20000.00", "20000.00"));

        mockMvc.perform(get("/clinic/jobs/9"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("This job is closed")))
                .andExpect(content().string(not(containsString("Record payment"))))
                .andExpect(content().string(not(containsString("Mark completed"))));
    }

    @Test
    void showJob_forAnUnknownJob_goesBackToTheListWithAMessage() throws Exception {
        when(clinicManagementService.getJobById(99L)).thenThrow(new ResourceNotFoundException("Clinic job", 99L));

        mockMvc.perform(get("/clinic/jobs/99"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clinic"))
                .andExpect(flash().attribute("errorMessage", "Clinic job with id 99 was not found"));
    }

    @Test
    void changeStatus_whenTheBackendRefuses_showsTheBackendMessage() throws Exception {
        String message = "The tyre cannot be collected until the job is fully paid. Outstanding balance: 20000.00";
        when(clinicManagementService.changeStatus(8L, ClinicJobStatus.COLLECTED))
                .thenThrow(new BusinessRuleException(message));

        mockMvc.perform(post("/clinic/jobs/8/status").param("status", "COLLECTED"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clinic/jobs/8"))
                .andExpect(flash().attribute("errorMessage", message));
    }

    @Test
    void changeStatus_withAnAllowedMove_showsASuccessMessage() throws Exception {
        mockMvc.perform(post("/clinic/jobs/8/status").param("status", "IN_PROGRESS"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clinic/jobs/8"))
                .andExpect(flash().attribute("successMessage", "Job status changed to In progress"));

        verify(clinicManagementService).changeStatus(8L, ClinicJobStatus.IN_PROGRESS);
    }

    @Test
    void removeService_callsTheServiceAndGoesBackToTheJob() throws Exception {
        mockMvc.perform(post("/clinic/jobs/8/services/12/remove"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clinic/jobs/8"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(clinicManagementService).removeService(8L, 12L);
    }

    @Test
    void recordPayment_usesTheJobIdFromTheAddressNotFromTheForm() throws Exception {
        when(clinicPaymentService.recordPayment(any(ClinicPaymentRequest.class)))
                .thenReturn(createPaymentResponse(createJobEntity(8L, "JOB-20261209-0001"), "35000.00"));

        // The hidden form field says job 99, but the address says job 8
        mockMvc.perform(post("/clinic/jobs/8/payments")
                        .param("clinicJobId", "99")
                        .param("amountPaid", "35000")
                        .param("paymentMethod", "CASH")
                        .param("referenceNumber", "CRCPT-0300"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clinic/jobs/8"))
                .andExpect(flash().attribute("successMessage",
                        "Payment of UGX 35,000 was recorded for job JOB-20261209-0001"));

        ArgumentCaptor<ClinicPaymentRequest> captor = ArgumentCaptor.forClass(ClinicPaymentRequest.class);
        verify(clinicPaymentService).recordPayment(captor.capture());
        assertEquals(8L, captor.getValue().getClinicJobId());
        assertEquals(PaymentMethod.CASH, captor.getValue().getPaymentMethod());
    }

    // ----- helpers that build the objects the services would return -----

    // The data the job page asks the services for
    private void stubJobPage(ClinicJobResponse job) {
        when(clinicManagementService.getJobById(job.getId())).thenReturn(job);
        when(customerService.getCustomerById(1L)).thenReturn(createCustomerResponse());

        List<com.autoxpress.dto.ClinicPaymentResponse> payments = new ArrayList<>();
        payments.add(createPaymentResponse(createJobEntity(job.getId(), job.getJobNumber()), "20000.00"));
        when(clinicPaymentService.getPaymentsByJob(job.getId())).thenReturn(payments);

        List<ClinicServiceResponse> services = new ArrayList<>();
        services.add(new ClinicServiceResponse(createCatalogueService()));
        when(clinicCatalogueService.getAllServices()).thenReturn(services);
    }

    private ClinicService createCatalogueService() {
        ClinicService service = new ClinicService();
        ReflectionTestUtils.setField(service, "id", 1L);
        service.setName("Puncture repair");
        service.setStandardCharge(new BigDecimal("15000.00"));
        return service;
    }

    private ClinicJob createJobEntity(long id, String jobNumber) {
        ClinicJob job = new ClinicJob();
        ReflectionTestUtils.setField(job, "id", id);
        job.setJobNumber(jobNumber);
        return job;
    }

    private ClinicJobResponse createJobResponse(long id, String jobNumber, ClinicJobStatus status,
                                                String total, String paid) {
        Customer customer = new Customer();
        ReflectionTestUtils.setField(customer, "id", 1L);
        customer.setName("Mukasa Auto Garage");

        BigDecimal totalCharge = new BigDecimal(total);
        BigDecimal amountPaid = new BigDecimal(paid);

        ClinicJobService line = new ClinicJobService();
        ReflectionTestUtils.setField(line, "id", 12L);
        line.setClinicService(createCatalogueService());
        line.setQuantity(1);
        line.setCharge(totalCharge);
        line.setLineTotal(totalCharge);

        ClinicJob job = createJobEntity(id, jobNumber);
        job.setCustomer(customer);
        job.setVehicleRegistration("UBA 123X");
        job.setTyreDescription("Front left 205/55R16");
        job.setReportedProblem("Slow puncture");
        job.setStatus(status);
        job.setTotalCharge(totalCharge);
        job.addService(line);

        return new ClinicJobResponse(job, amountPaid, totalCharge.subtract(amountPaid),
                PaymentStatus.calculate(totalCharge, amountPaid));
    }

    private CustomerResponse createCustomerResponse() {
        Customer customer = new Customer();
        ReflectionTestUtils.setField(customer, "id", 1L);
        customer.setName("Mukasa Auto Garage");
        customer.setCustomerType(CustomerType.ORGANIZATION);
        customer.setPhone("0700123456");
        return new CustomerResponse(customer);
    }

    private ClinicPaymentResponse createPaymentResponse(ClinicJob job, String amount) {
        ClinicPayment payment = new ClinicPayment();
        payment.setClinicJob(job);
        payment.setAmountPaid(new BigDecimal(amount));
        payment.setPaymentMethod(PaymentMethod.CASH);
        payment.setReferenceNumber("RCPT-0200");
        return new ClinicPaymentResponse(payment);
    }

    private ClinicReportResponse createReport() {
        Map<String, Long> jobsByStatus = new LinkedHashMap<>();
        jobsByStatus.put("RECEIVED", 1L);
        jobsByStatus.put("IN_PROGRESS", 1L);
        jobsByStatus.put("COMPLETED", 1L);
        jobsByStatus.put("COLLECTED", 2L);
        jobsByStatus.put("CANCELLED", 1L);

        ClinicReportResponse report = new ClinicReportResponse();
        report.setTotalJobs(6);
        report.setJobsByStatus(jobsByStatus);
        report.setTotalBilled(new BigDecimal("139000.00"));
        report.setRevenueReceived(new BigDecimal("104000.00"));
        report.setOutstandingBalance(new BigDecimal("35000.00"));
        return report;
    }
}