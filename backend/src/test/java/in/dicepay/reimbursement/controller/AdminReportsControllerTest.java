package in.dicepay.reimbursement.controller;

import in.dicepay.reimbursement.dto.report.*;
import in.dicepay.reimbursement.security.JwtAuthFilter;
import in.dicepay.reimbursement.service.ReportService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AdminReportsController.class)
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("AdminReportsController Tests")
@SuppressWarnings("null")
class AdminReportsControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @MockBean private ReportService reportService;
    @MockBean private JwtAuthFilter jwtAuthFilter;

    @BeforeEach
    void setUp() {
        var auth = new UsernamePasswordAuthenticationToken(
                UUID.randomUUID().toString(), null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test @DisplayName("GET /admin/reports/summary")
    void testGetSummary() throws Exception {
        ReportSummaryDTO summary = ReportSummaryDTO.builder()
                .totalClaims(100).pendingClaims(20).approvedClaims(60).rejectedClaims(20)
                .totalAmount(BigDecimal.valueOf(50000)).approvalRate(60.0).build();
        when(reportService.getSummary()).thenReturn(summary);

        mockMvc.perform(get("/admin/reports/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalClaims").value(100));
    }

    @Test @DisplayName("GET /admin/reports/analytics")
    void testGetAnalytics() throws Exception {
        AnalyticsDTO analytics = AnalyticsDTO.builder()
                .pendingOver3Days(5).pendingOver7Days(2).oldestPendingDays(10).build();
        when(reportService.getAnalytics()).thenReturn(analytics);

        mockMvc.perform(get("/admin/reports/analytics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pendingOver3Days").value(5));
    }

    @Test @DisplayName("GET /admin/reports/trends")
    void testGetTrends() throws Exception {
        TrendDataPointDTO point = TrendDataPointDTO.builder()
                .period("2026-01").claimCount(10).totalAmount(BigDecimal.valueOf(5000)).build();
        when(reportService.getMonthlyTrends(12)).thenReturn(List.of(point));

        mockMvc.perform(get("/admin/reports/trends"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].period").value("2026-01"));
    }

    @Test @DisplayName("GET /admin/reports/category-breakdown")
    void testGetCategoryBreakdown() throws Exception {
        CategoryBreakdownDTO cat = CategoryBreakdownDTO.builder()
                .category("TRAVEL").claimCount(5).totalAmount(BigDecimal.valueOf(2500)).build();
        when(reportService.getCategoryBreakdown(any(), any())).thenReturn(List.of(cat));

        mockMvc.perform(get("/admin/reports/category-breakdown"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category").value("TRAVEL"));
    }

    @Test @DisplayName("GET /admin/reports/top-claimants")
    void testGetTopClaimants() throws Exception {
        TopClaimantDTO top = TopClaimantDTO.builder()
                .name("Test User").claimCount(10).totalAmount(BigDecimal.valueOf(5000)).build();
        when(reportService.getTopClaimants(anyInt(), any(), any())).thenReturn(List.of(top));

        mockMvc.perform(get("/admin/reports/top-claimants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Test User"));
    }

    @Test @DisplayName("GET /admin/reports/export/csv")
    void testExportCsv() throws Exception {
        doAnswer(invocation -> {
            java.io.OutputStream out = invocation.getArgument(3);
            out.write("id,title\n".getBytes());
            return null;
        }).when(reportService).streamClaimsCsv(any(), any(), any(), any());

        mockMvc.perform(get("/admin/reports/export/csv"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("attachment")));
    }

    @Test @DisplayName("POST /admin/reports/email")
    void testEmailReport() throws Exception {
        ReportEmailRequestDTO req = new ReportEmailRequestDTO();
        req.setEmail("admin@example.com");
        doNothing().when(reportService).emailClaimsCsvReport(any(), any(), any(), any());

        mockMvc.perform(post("/admin/reports/email").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Report sent successfully"));
    }
}
