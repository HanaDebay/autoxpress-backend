package com.autoxpress.controller;

import com.autoxpress.dto.DashboardResponse;
import com.autoxpress.dto.SalesReportResponse;
import com.autoxpress.service.ReportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(com.autoxpress.TestSecurityConfig.class)
@WebMvcTest(ReportController.class)
class ReportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReportService reportService;

    @Test
    void getDashboard_returns200WithTheFigures() throws Exception {
        DashboardResponse dashboard = new DashboardResponse();
        dashboard.setSalesToday(new BigDecimal("500000.00"));
        dashboard.setClinicJobCount(7);
        when(reportService.getDashboard()).thenReturn(dashboard);

        mockMvc.perform(get("/api/reports/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.salesToday").value(500000.00))
                .andExpect(jsonPath("$.clinicJobCount").value(7));
    }

    @Test
    void getSalesReport_passesTheDatesToTheService() throws Exception {
        when(reportService.getSalesReport(any(), any())).thenReturn(new SalesReportResponse());

        mockMvc.perform(get("/api/reports/sales")
                        .param("from", "2026-12-01")
                        .param("to", "2026-12-04"))
                .andExpect(status().isOk());

        verify(reportService).getSalesReport(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 4));
    }

    @Test
    void getSalesReport_withAnInvalidDate_returns400AndNeverCallsTheService() throws Exception {
        mockMvc.perform(get("/api/reports/sales").param("from", "not-a-date"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("parameter 'from'")));

        verify(reportService, never()).getSalesReport(any(), any());
    }
}