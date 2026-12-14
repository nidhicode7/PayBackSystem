package in.dicepay.reimbursement.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import in.dicepay.reimbursement.dto.*;
import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.enums.ExpenseCategory;
import in.dicepay.reimbursement.security.JwtAuthFilter;
import in.dicepay.reimbursement.service.ExpenseClaimService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AdminClaimController.class)
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("AdminClaimController Tests")
@SuppressWarnings("null")
class AdminClaimControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @MockBean private ExpenseClaimService expenseClaimService;
    @MockBean private JwtAuthFilter jwtAuthFilter;

    private UUID adminId;
    private UUID claimId;
    private ExpenseClaimResponseDTO claimResponse;

    @BeforeEach
    void setUp() {
        adminId = UUID.randomUUID();
        claimId = UUID.randomUUID();
        claimResponse = ExpenseClaimResponseDTO.builder()
                .id(claimId).title("Travel").amount(BigDecimal.valueOf(500))
                .status(ClaimStatus.PENDING).expenseType(ExpenseCategory.TRAVEL)
                .expenseDate(LocalDate.now()).build();
        var auth = new UsernamePasswordAuthenticationToken(
                adminId.toString(), null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test @DisplayName("GET /admin/claims - List all claims")
    void testListAllClaims() throws Exception {
        Page<ExpenseClaimResponseDTO> page = new PageImpl<>(List.of(claimResponse));
        when(expenseClaimService.getAllClaimsFiltered(any(), any(), any(), any(), any(), any(), any(), any(Pageable.class)))
                .thenReturn(page);

        mockMvc.perform(get("/admin/claims"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Travel"));
    }

    @Test @DisplayName("GET /admin/claims with filters")
    void testListAllClaims_WithFilters() throws Exception {
        Page<ExpenseClaimResponseDTO> page = new PageImpl<>(List.of(claimResponse));
        when(expenseClaimService.getAllClaimsFiltered(any(), any(), any(), any(), any(), any(), any(), any(Pageable.class)))
                .thenReturn(page);

        mockMvc.perform(get("/admin/claims")
                        .param("status", "PENDING")
                        .param("expenseType", "TRAVEL")
                        .param("search", "test")
                        .param("sortBy", "amount")
                        .param("sortOrder", "asc")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk());
    }

    @Test @DisplayName("GET /admin/claims/stats")
    void testGetDashboardStats() throws Exception {
        DashboardStatsDTO stats = DashboardStatsDTO.builder()
                .total(10).pending(3).approved(5).rejected(2)
                .totalAmount(BigDecimal.valueOf(5000)).build();
        when(expenseClaimService.getDashboardStats()).thenReturn(stats);

        mockMvc.perform(get("/admin/claims/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(10))
                .andExpect(jsonPath("$.pending").value(3));
    }

    @Test @DisplayName("GET /admin/claims/weekly-stats")
    void testGetWeeklyStats() throws Exception {
        WeeklyClaimStatsDTO weekly = WeeklyClaimStatsDTO.builder()
                .data(List.of(WeeklyClaimStatsDTO.DayCount.builder().day("Mon").claims(5).build()))
                .build();
        when(expenseClaimService.getWeeklyStats(0)).thenReturn(weekly);

        mockMvc.perform(get("/admin/claims/weekly-stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].day").value("Mon"));
    }

    @Test @DisplayName("GET /admin/claims/{claimId}")
    void testGetClaimById() throws Exception {
        when(expenseClaimService.getClaimById(claimId)).thenReturn(claimResponse);

        mockMvc.perform(get("/admin/claims/{claimId}", claimId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(claimId.toString()));
    }

    @Test @DisplayName("PUT /admin/claims/{claimId} - Approve")
    void testReviewClaim_Approve() throws Exception {
        ExpenseClaimReviewDTO review = ExpenseClaimReviewDTO.builder()
                .status(ClaimStatus.APPROVED).adminComment("Looks good").build();
        ExpenseClaimResponseDTO approved = ExpenseClaimResponseDTO.builder()
                .id(claimId).status(ClaimStatus.APPROVED).title("Travel").build();
        when(expenseClaimService.reviewClaim(eq(claimId), any(ExpenseClaimReviewDTO.class), eq(adminId)))
                .thenReturn(approved);

        mockMvc.perform(put("/admin/claims/{claimId}", claimId).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(review)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test @DisplayName("PUT /admin/claims/{claimId} - Reject")
    void testReviewClaim_Reject() throws Exception {
        ExpenseClaimReviewDTO review = ExpenseClaimReviewDTO.builder()
                .status(ClaimStatus.REJECTED).adminComment("Not valid").build();
        ExpenseClaimResponseDTO rejected = ExpenseClaimResponseDTO.builder()
                .id(claimId).status(ClaimStatus.REJECTED).title("Travel").build();
        when(expenseClaimService.reviewClaim(eq(claimId), any(ExpenseClaimReviewDTO.class), eq(adminId)))
                .thenReturn(rejected);

        mockMvc.perform(put("/admin/claims/{claimId}", claimId).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(review)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));
    }
}
