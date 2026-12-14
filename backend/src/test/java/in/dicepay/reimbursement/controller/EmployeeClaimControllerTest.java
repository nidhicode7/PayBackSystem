package in.dicepay.reimbursement.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import in.dicepay.reimbursement.dto.*;
import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.enums.ExpenseCategory;
import in.dicepay.reimbursement.security.SecurityUtils;
import in.dicepay.reimbursement.service.ExpenseClaimService;
import in.dicepay.reimbursement.service.ReportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.mockito.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.*;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Unit tests for {@link EmployeeClaimController}.
 * Tests all employee-level claim operations using MockMvc.
 */
@SuppressWarnings("null")
@WebMvcTest(EmployeeClaimController.class)
@DisplayName("EmployeeClaimController Tests")
class EmployeeClaimControllerTest {

        @Autowired
        private MockMvc mockMvc;

        @MockBean
        private ExpenseClaimService expenseClaimService;

        @MockBean
        private ReportService reportService;

        @MockBean
        private in.dicepay.reimbursement.util.JwtUtil jwtUtil;

        @Autowired
        private ObjectMapper objectMapper;

        private UUID testUserId;
        private UUID testClaimId;
        private ExpenseClaimRequestDTO validRequestDTO;
        private ExpenseClaimResponseDTO mockResponseDTO;
        private ExpenseClaimSummaryDTO mockSummaryDTO;

        @BeforeEach
        void setUp() {
                testUserId = UUID.randomUUID();
                testClaimId = UUID.randomUUID();

                validRequestDTO = ExpenseClaimRequestDTO.builder()
                                .title("Business Lunch")
                                .description("Client meeting lunch")
                                .expenseType(ExpenseCategory.MEALS)
                                .amount(new BigDecimal("150.00"))
                                .expenseDate(LocalDate.now().minusDays(1))
                                .build();

                mockResponseDTO = ExpenseClaimResponseDTO.builder()
                                .id(testClaimId)
                                .title("Business Lunch")
                                .description("Client meeting lunch")
                                .expenseType(ExpenseCategory.MEALS)
                                .amount(new BigDecimal("150.00"))
                                .expenseDate(LocalDate.now().minusDays(1))
                                .status(ClaimStatus.PENDING)
                                .createdAt(OffsetDateTime.now())
                                .build();

                mockSummaryDTO = ExpenseClaimSummaryDTO.builder()
                                .id(testClaimId)
                                .title("Business Lunch")
                                .expenseType(ExpenseCategory.MEALS)
                                .amount(new BigDecimal("150.00"))
                                .expenseDate(LocalDate.now().minusDays(1))
                                .status(ClaimStatus.PENDING)
                                .createdAt(OffsetDateTime.now())
                                .build();
        }

        // ==================================================================
        // POST /claims — Create Claim Tests
        // ==================================================================

        /**
         * Test creating a new expense claim with valid data.
         * @throws Exception
         */
        @Test
        @WithMockUser(username = "employee@test.com", roles = "EMPLOYEE")
        @DisplayName("POST /claims - Should create claim successfully with valid data")
        void testCreateClaim_Success() throws Exception {
                // Mock SecurityUtils
                try (MockedStatic<SecurityUtils> securityUtilsMock = Mockito.mockStatic(SecurityUtils.class)) {
                        securityUtilsMock.when(SecurityUtils::getAuthenticatedUserId).thenReturn(testUserId);

                        when(expenseClaimService.createClaim(any(ExpenseClaimRequestDTO.class), any(), eq(testUserId)))
                                        .thenReturn(mockResponseDTO);

                        String claimJson = objectMapper.writeValueAsString(validRequestDTO);
                        MockMultipartFile claimPart = new MockMultipartFile(
                                        "claim",
                                        "",
                                        MediaType.APPLICATION_JSON_VALUE,
                                        claimJson.getBytes());

                        mockMvc.perform(multipart("/claims")
                                        .file(claimPart)
                                        .with(csrf())
                                        .contentType(MediaType.MULTIPART_FORM_DATA))
                                        .andExpect(status().isCreated())
                                        .andExpect(jsonPath("$.id").value(testClaimId.toString()))
                                        .andExpect(jsonPath("$.title").value("Business Lunch"))
                                        .andExpect(jsonPath("$.status").value("PENDING"));

                        verify(expenseClaimService, times(1))
                                        .createClaim(any(ExpenseClaimRequestDTO.class), any(), eq(testUserId));
                }
        }

        /**
         * Test creating a new expense claim with a receipt attachment.
         * @throws Exception
         */
        @Test
        @WithMockUser(username = "employee@test.com", roles = "EMPLOYEE")
        @DisplayName("POST /claims - Should create claim with receipt attachment")
        void testCreateClaim_WithReceipt() throws Exception {
                try (MockedStatic<SecurityUtils> securityUtilsMock = Mockito.mockStatic(SecurityUtils.class)) {
                        securityUtilsMock.when(SecurityUtils::getAuthenticatedUserId).thenReturn(testUserId);

                        when(expenseClaimService.createClaim(any(ExpenseClaimRequestDTO.class), any(), eq(testUserId)))
                                        .thenReturn(mockResponseDTO);

                        String claimJson = objectMapper.writeValueAsString(validRequestDTO);
                        MockMultipartFile claimPart = new MockMultipartFile(
                                        "claim",
                                        "",
                                        MediaType.APPLICATION_JSON_VALUE,
                                        claimJson.getBytes());
                        MockMultipartFile receiptPart = new MockMultipartFile(
                                        "receipt",
                                        "receipt.pdf",
                                        "application/pdf",
                                        "dummy receipt content".getBytes());

                        mockMvc.perform(multipart("/claims")
                                        .file(claimPart)
                                        .file(receiptPart)
                                        .with(csrf())
                                        .contentType(MediaType.MULTIPART_FORM_DATA))
                                        .andExpect(status().isCreated());

                        verify(expenseClaimService, times(1))
                                        .createClaim(any(ExpenseClaimRequestDTO.class), any(MockMultipartFile.class),
                                                        eq(testUserId));
                }
        }

        /**
         * Test creating a new expense claim with invalid data (missing title).
         * @throws Exception
         */
        @Test
        @WithMockUser(username = "employee@test.com", roles = "EMPLOYEE")
        @DisplayName("POST /claims - Should fail with invalid data (missing title)")
        void testCreateClaim_InvalidData() throws Exception {
                try (MockedStatic<SecurityUtils> securityUtilsMock = Mockito.mockStatic(SecurityUtils.class)) {
                        securityUtilsMock.when(SecurityUtils::getAuthenticatedUserId).thenReturn(testUserId);

                        ExpenseClaimRequestDTO invalidRequest = ExpenseClaimRequestDTO.builder()
                                        .description("Missing title")
                                        .expenseType(ExpenseCategory.MEALS)
                                        .amount(new BigDecimal("150.00"))
                                        .expenseDate(LocalDate.now())
                                        .build();

                        String claimJson = objectMapper.writeValueAsString(invalidRequest);
                        MockMultipartFile claimPart = new MockMultipartFile(
                                        "claim",
                                        "",
                                        MediaType.APPLICATION_JSON_VALUE,
                                        claimJson.getBytes());

                        mockMvc.perform(multipart("/claims")
                                        .file(claimPart)
                                        .with(csrf())
                                        .contentType(MediaType.MULTIPART_FORM_DATA))
                                        .andExpect(status().isBadRequest());
                }
        }

        // ==================================================================
        // GET /claims/my — List Claims Tests
        // ==================================================================

        @Test
        @WithMockUser(username = "employee@test.com", roles = "EMPLOYEE")
        @DisplayName("GET /claims/my - Should return paginated claims for authenticated user")
        void testGetMyClaims_Success() throws Exception {
                try (MockedStatic<SecurityUtils> securityUtilsMock = Mockito.mockStatic(SecurityUtils.class)) {
                        securityUtilsMock.when(SecurityUtils::getAuthenticatedUserId).thenReturn(testUserId);

                        List<ExpenseClaimSummaryDTO> claims = Arrays.asList(mockSummaryDTO);
                        Page<ExpenseClaimSummaryDTO> page = new PageImpl<>(claims, PageRequest.of(0, 20), 1);

                        when(expenseClaimService.getMyClaimsPage(eq(testUserId), any(ExpenseClaimSearchCriteria.class),
                                        any(Pageable.class)))
                                        .thenReturn(page);

                        mockMvc.perform(get("/claims/my")
                                        .with(csrf()))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.content", hasSize(1)))
                                        .andExpect(jsonPath("$.content[0].id").value(testClaimId.toString()))
                                        .andExpect(jsonPath("$.totalElements").value(1));

                        verify(expenseClaimService, times(1))
                                        .getMyClaimsPage(eq(testUserId), any(ExpenseClaimSearchCriteria.class),
                                                        any(Pageable.class));
                }
        }

        @Test
        @WithMockUser(username = "employee@test.com", roles = "EMPLOYEE")
        @DisplayName("GET /claims/my - Should apply status filter")
        void testGetMyClaims_WithStatusFilter() throws Exception {
                try (MockedStatic<SecurityUtils> securityUtilsMock = Mockito.mockStatic(SecurityUtils.class)) {
                        securityUtilsMock.when(SecurityUtils::getAuthenticatedUserId).thenReturn(testUserId);

                        List<ExpenseClaimSummaryDTO> claims = Arrays.asList(mockSummaryDTO);
                        Page<ExpenseClaimSummaryDTO> page = new PageImpl<>(claims, PageRequest.of(0, 20), 1);

                        when(expenseClaimService.getMyClaimsPage(eq(testUserId), any(ExpenseClaimSearchCriteria.class),
                                        any(Pageable.class)))
                                        .thenReturn(page);

                        mockMvc.perform(get("/claims/my")
                                        .param("status", "PENDING")
                                        .with(csrf()))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.content", hasSize(1)));

                        verify(expenseClaimService, times(1))
                                        .getMyClaimsPage(eq(testUserId), argThat(
                                                        criteria -> criteria.getStatus() == ClaimStatus.PENDING),
                                                        any(Pageable.class));
                }
        }

        @Test
        @WithMockUser(username = "employee@test.com", roles = "EMPLOYEE")
        @DisplayName("GET /claims/my - Should apply multiple filters")
        void testGetMyClaims_WithMultipleFilters() throws Exception {
                try (MockedStatic<SecurityUtils> securityUtilsMock = Mockito.mockStatic(SecurityUtils.class)) {
                        securityUtilsMock.when(SecurityUtils::getAuthenticatedUserId).thenReturn(testUserId);

                        Page<ExpenseClaimSummaryDTO> page = new PageImpl<>(Collections.emptyList(),
                                        PageRequest.of(0, 20), 0);

                        when(expenseClaimService.getMyClaimsPage(eq(testUserId), any(ExpenseClaimSearchCriteria.class),
                                        any(Pageable.class)))
                                        .thenReturn(page);

                        mockMvc.perform(get("/claims/my")
                                        .param("status", "APPROVED")
                                        .param("expenseType", "MEALS")
                                        .param("minAmount", "100.00")
                                        .param("maxAmount", "500.00")
                                        .param("search", "lunch")
                                        .with(csrf()))
                                        .andExpect(status().isOk());

                        verify(expenseClaimService, times(1))
                                        .getMyClaimsPage(eq(testUserId), argThat(criteria -> criteria
                                                        .getStatus() == ClaimStatus.APPROVED &&
                                                        criteria.getExpenseType() == ExpenseCategory.MEALS &&
                                                        criteria.getMinAmount().compareTo(new BigDecimal("100.00")) == 0
                                                        &&
                                                        criteria.getMaxAmount().compareTo(new BigDecimal("500.00")) == 0
                                                        &&
                                                        "lunch".equals(criteria.getSearch())), any(Pageable.class));
                }
        }

        @Test
        @WithMockUser(username = "employee@test.com", roles = "EMPLOYEE")
        @DisplayName("GET /claims/my - Should handle pagination parameters")
        void testGetMyClaims_WithPagination() throws Exception {
                try (MockedStatic<SecurityUtils> securityUtilsMock = Mockito.mockStatic(SecurityUtils.class)) {
                        securityUtilsMock.when(SecurityUtils::getAuthenticatedUserId).thenReturn(testUserId);

                        Page<ExpenseClaimSummaryDTO> page = new PageImpl<>(Collections.emptyList(),
                                        PageRequest.of(1, 10), 0);

                        when(expenseClaimService.getMyClaimsPage(eq(testUserId), any(ExpenseClaimSearchCriteria.class),
                                        any(Pageable.class)))
                                        .thenReturn(page);

                        mockMvc.perform(get("/claims/my")
                                        .param("page", "1")
                                        .param("size", "10")
                                        .with(csrf()))
                                        .andExpect(status().isOk());

                        verify(expenseClaimService, times(1))
                                        .getMyClaimsPage(eq(testUserId), any(ExpenseClaimSearchCriteria.class),
                                                        argThat(pageable -> pageable.getPageNumber() == 1
                                                                        && pageable.getPageSize() == 10));
                }
        }

        // ==================================================================
        // GET /claims/my/{claimId} — Get Claim By ID Tests
        // ==================================================================
        @Test
        @WithMockUser(username = "employee@test.com", roles = "EMPLOYEE")
        @DisplayName("GET /claims/my/{claimId} - Should return claim details")
        void testGetMyClaimById_Success() throws Exception {
                try (MockedStatic<SecurityUtils> securityUtilsMock = Mockito.mockStatic(SecurityUtils.class)) {
                        securityUtilsMock.when(SecurityUtils::getAuthenticatedUserId).thenReturn(testUserId);

                        when(expenseClaimService.getMyClaimById(testClaimId, testUserId))
                                        .thenReturn(mockResponseDTO);

                        mockMvc.perform(get("/claims/my/{claimId}", testClaimId)
                                        .with(csrf()))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.id").value(testClaimId.toString()))
                                        .andExpect(jsonPath("$.title").value("Business Lunch"));

                        verify(expenseClaimService, times(1))
                                        .getMyClaimById(testClaimId, testUserId);
                }
        }

        // ==================================================================
        // GET /claims/my/summary — Dashboard Summary Tests
        // ==================================================================
        @Test
        @WithMockUser(username = "employee@test.com", roles = "EMPLOYEE")
        @DisplayName("GET /claims/my/summary - Should return dashboard summary")
        void testGetMyDashboardSummary_Success() throws Exception {
                try (MockedStatic<SecurityUtils> securityUtilsMock = Mockito.mockStatic(SecurityUtils.class)) {
                        securityUtilsMock.when(SecurityUtils::getAuthenticatedUserId).thenReturn(testUserId);

                        ExpenseDashboardSummaryDTO summaryDTO = ExpenseDashboardSummaryDTO.builder()
                                        .totalAmount(new BigDecimal("1000.00"))
                                        .pendingAmount(new BigDecimal("300.00"))
                                        .approvedAmount(new BigDecimal("500.00"))
                                        .rejectedAmount(new BigDecimal("200.00"))
                                        .totalCount(10L)
                                        .pendingCount(3L)
                                        .approvedCount(5L)
                                        .rejectedCount(2L)
                                        .monthlyTotals(Collections.emptyList())
                                        .build();

                        when(expenseClaimService.getMyDashboardSummary(testUserId))
                                        .thenReturn(summaryDTO);

                        mockMvc.perform(get("/claims/my/summary")
                                        .with(csrf()))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.totalAmount").value(1000.00))
                                        .andExpect(jsonPath("$.totalCount").value(10));

                        verify(expenseClaimService, times(1))
                                        .getMyDashboardSummary(testUserId);
                }
        }

        // ==================================================================
        // PUT /claims/my/{claimId} — Update Claim Tests
        // ==================================================================

        /**
         * Test updating an existing expense claim with valid data.
         * @throws Exception
         */
        @Test
        @WithMockUser(username = "employee@test.com", roles = "EMPLOYEE")
        @DisplayName("PUT /claims/my/{claimId} - Should update claim successfully")
        void testUpdateClaim_Success() throws Exception {
                try (MockedStatic<SecurityUtils> securityUtilsMock = Mockito.mockStatic(SecurityUtils.class)) {
                        securityUtilsMock.when(SecurityUtils::getAuthenticatedUserId).thenReturn(testUserId);

                        ExpenseClaimResponseDTO updatedResponse = mockResponseDTO;
                        updatedResponse.setTitle("Updated Title");

                        when(expenseClaimService.updateClaimResponseDTO(eq(testClaimId),
                                        any(ExpenseClaimRequestDTO.class),
                                        any(), eq(testUserId)))
                                        .thenReturn(updatedResponse);

                        ExpenseClaimRequestDTO updateRequest = ExpenseClaimRequestDTO.builder()
                                        .title("Updated Title")
                                        .description("Updated description")
                                        .expenseType(ExpenseCategory.MEALS)
                                        .amount(new BigDecimal("200.00"))
                                        .expenseDate(LocalDate.now().minusDays(1))
                                        .build();

                        String claimJson = objectMapper.writeValueAsString(updateRequest);
                        MockMultipartFile claimPart = new MockMultipartFile(
                                        "claim",
                                        "",
                                        MediaType.APPLICATION_JSON_VALUE,
                                        claimJson.getBytes());

                        mockMvc.perform(multipart("/claims/my/{claimId}", testClaimId)
                                        .file(claimPart)
                                        .with(request -> {
                                                request.setMethod("PUT");
                                                return request;
                                        })
                                        .with(csrf())
                                        .contentType(MediaType.MULTIPART_FORM_DATA))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.title").value("Updated Title"));

                        verify(expenseClaimService, times(1))
                                        .updateClaimResponseDTO(eq(testClaimId), any(ExpenseClaimRequestDTO.class),
                                                        any(), eq(testUserId));
                }
        }

        // ==================================================================
        // DELETE /claims/my/{claimId} — Delete Claim Tests
        // ==================================================================

        /**
         * Test deleting an existing expense claim.
         * @throws Exception
         */
        @Test
        @WithMockUser(username = "employee@test.com", roles = "EMPLOYEE")
        @DisplayName("DELETE /claims/my/{claimId} - Should delete claim successfully")
        void testDeleteClaim_Success() throws Exception {
                try (MockedStatic<SecurityUtils> securityUtilsMock = Mockito.mockStatic(SecurityUtils.class)) {
                        securityUtilsMock.when(SecurityUtils::getAuthenticatedUserId).thenReturn(testUserId);

                        doNothing().when(expenseClaimService).deleteClaim(testClaimId, testUserId);

                        mockMvc.perform(delete("/claims/my/{claimId}", testClaimId)
                                        .with(csrf()))
                                        .andExpect(status().isNoContent());

                        verify(expenseClaimService, times(1))
                                        .deleteClaim(testClaimId, testUserId);
                }
        }

        // ==================================================================
        // PUT /claims/my/{claimId}/request-reopen — Request Reopen Tests
        // ==================================================================

        /**
         * Test requesting to reopen a closed/rejected claim.
         * @throws Exception
         */
        @Test
        @WithMockUser(username = "employee@test.com", roles = "EMPLOYEE")
        @DisplayName("PUT /claims/my/{claimId}/request-reopen - Should request reopen successfully")
        void testRequestReopenClaim_Success() throws Exception {
                try (MockedStatic<SecurityUtils> securityUtilsMock = Mockito.mockStatic(SecurityUtils.class)) {
                        securityUtilsMock.when(SecurityUtils::getAuthenticatedUserId).thenReturn(testUserId);

                        ExpenseClaimResponseDTO reopenResponse = mockResponseDTO;
                        reopenResponse.setStatus(ClaimStatus.REQUEST_FOR_REOPENING);

                        when(expenseClaimService.requestReopenClaim(testClaimId, testUserId))
                                        .thenReturn(reopenResponse);

                        mockMvc.perform(put("/claims/my/{claimId}/request-reopen", testClaimId)
                                        .with(csrf()))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.status").value("REQUEST_FOR_REOPENING"));

                        verify(expenseClaimService, times(1))
                                        .requestReopenClaim(testClaimId, testUserId);
                }
        }

        // ==================================================================
        // POST /claims/my/export — Export Claims Tests
        // ==================================================================
        @Test
        @WithMockUser(username = "employee@test.com", roles = "EMPLOYEE")
        @DisplayName("POST /claims/my/export - Should trigger email export")
        void testExportMyClaims_Success() throws Exception {
                try (MockedStatic<SecurityUtils> securityUtilsMock = Mockito.mockStatic(SecurityUtils.class)) {
                        securityUtilsMock.when(SecurityUtils::getAuthenticatedUserId).thenReturn(testUserId);

                        doNothing().when(reportService).emailEmployeeClaimsCsvReport(eq(testUserId), any(),
                                        any(ExpenseClaimSearchCriteria.class));

                        mockMvc.perform(post("/claims/my/export")
                                        .param("status", "APPROVED")
                                        .with(csrf()))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.message").exists());

                        verify(reportService, times(1))
                                        .emailEmployeeClaimsCsvReport(eq(testUserId), any(),
                                                        any(ExpenseClaimSearchCriteria.class));
                }
        }

        @Test
        @WithMockUser(username = "employee@test.com", roles = "EMPLOYEE")
        @DisplayName("POST /claims/my/export - Should handle export with filters")
        void testExportMyClaims_WithFilters() throws Exception {
                try (MockedStatic<SecurityUtils> securityUtilsMock = Mockito.mockStatic(SecurityUtils.class)) {
                        securityUtilsMock.when(SecurityUtils::getAuthenticatedUserId).thenReturn(testUserId);

                        doNothing().when(reportService).emailEmployeeClaimsCsvReport(eq(testUserId), any(),
                                        any(ExpenseClaimSearchCriteria.class));

                        mockMvc.perform(post("/claims/my/export")
                                        .param("status", "APPROVED")
                                        .param("expenseType", "MEALS")
                                        .param("minAmount", "100.00")
                                        .param("search", "lunch")
                                        .with(csrf()))
                                        .andExpect(status().isOk());

                        verify(reportService, times(1))
                                        .emailEmployeeClaimsCsvReport(eq(testUserId), any(),
                                                        argThat(criteria -> criteria.getStatus() == ClaimStatus.APPROVED
                                                                        &&
                                                                        criteria.getExpenseType() == ExpenseCategory.MEALS
                                                                        &&
                                                                        criteria.getMinAmount().compareTo(
                                                                                        new BigDecimal("100.00")) == 0
                                                                        &&
                                                                        "lunch".equals(criteria.getSearch())));
                }
        }

        // ==================================================================
        // Sorting & Pagination Tests
        // ==================================================================
        @Test
        @WithMockUser(username = "employee@test.com", roles = "EMPLOYEE")
        @DisplayName("GET /claims/my - Should handle multi-field sorting")
        void testGetMyClaims_MultiFieldSorting() throws Exception {
                try (MockedStatic<SecurityUtils> securityUtilsMock = Mockito.mockStatic(SecurityUtils.class)) {
                        securityUtilsMock.when(SecurityUtils::getAuthenticatedUserId).thenReturn(testUserId);

                        Page<ExpenseClaimSummaryDTO> page = new PageImpl<>(Collections.emptyList(),
                                        PageRequest.of(0, 20), 0);

                        when(expenseClaimService.getMyClaimsPage(eq(testUserId), any(ExpenseClaimSearchCriteria.class),
                                        any(Pageable.class)))
                                        .thenReturn(page);

                        mockMvc.perform(get("/claims/my")
                                        .param("sortBy", "status")
                                        .param("sortBy", "amount")
                                        .param("sortOrder", "asc")
                                        .param("sortOrder", "desc")
                                        .with(csrf()))
                                        .andExpect(status().isOk());

                        verify(expenseClaimService, times(1))
                                        .getMyClaimsPage(eq(testUserId), any(ExpenseClaimSearchCriteria.class),
                                                        argThat(pageable -> pageable.getSort().isSorted()));
                }
        }

        @Test
        @WithMockUser(username = "employee@test.com", roles = "EMPLOYEE")
        @DisplayName("GET /claims/my - Should handle invalid sort field and fall back to default")
        void testGetMyClaims_InvalidSortField() throws Exception {
                try (MockedStatic<SecurityUtils> securityUtilsMock = Mockito.mockStatic(SecurityUtils.class)) {
                        securityUtilsMock.when(SecurityUtils::getAuthenticatedUserId).thenReturn(testUserId);

                        Page<ExpenseClaimSummaryDTO> page = new PageImpl<>(Collections.emptyList(),
                                        PageRequest.of(0, 20), 0);

                        when(expenseClaimService.getMyClaimsPage(eq(testUserId), any(ExpenseClaimSearchCriteria.class),
                                        any(Pageable.class)))
                                        .thenReturn(page);

                        mockMvc.perform(get("/claims/my")
                                        .param("sortBy", "invalidField")
                                        .with(csrf()))
                                        .andExpect(status().isOk());

                        verify(expenseClaimService, times(1))
                                        .getMyClaimsPage(eq(testUserId), any(ExpenseClaimSearchCriteria.class),
                                                        argThat(pageable -> pageable.getSort().isSorted()));
                }
        }

        @Test
        @WithMockUser(username = "employee@test.com", roles = "EMPLOYEE")
        @DisplayName("GET /claims/my - Should handle both ascending and descending sort orders")
        void testGetMyClaims_SortDirections() throws Exception {
                try (MockedStatic<SecurityUtils> securityUtilsMock = Mockito.mockStatic(SecurityUtils.class)) {
                        securityUtilsMock.when(SecurityUtils::getAuthenticatedUserId).thenReturn(testUserId);

                        Page<ExpenseClaimSummaryDTO> page = new PageImpl<>(Collections.emptyList(),
                                        PageRequest.of(0, 20), 0);

                        when(expenseClaimService.getMyClaimsPage(eq(testUserId), any(ExpenseClaimSearchCriteria.class),
                                        any(Pageable.class)))
                                        .thenReturn(page);

                        // Test ascending
                        mockMvc.perform(get("/claims/my")
                                        .param("sortBy", "amount")
                                        .param("sortOrder", "asc")
                                        .with(csrf()))
                                        .andExpect(status().isOk());

                        // Test descending
                        mockMvc.perform(get("/claims/my")
                                        .param("sortBy", "expenseDate")
                                        .param("sortOrder", "desc")
                                        .with(csrf()))
                                        .andExpect(status().isOk());

                        verify(expenseClaimService, times(2))
                                        .getMyClaimsPage(eq(testUserId), any(ExpenseClaimSearchCriteria.class),
                                                        any(Pageable.class));
                }
        }

        @Test
        @WithMockUser(username = "employee@test.com", roles = "EMPLOYEE")
        @DisplayName("GET /claims/my - Should cap page size at maximum")
        void testGetMyClaims_ExceedMaxPageSize() throws Exception {
                try (MockedStatic<SecurityUtils> securityUtilsMock = Mockito.mockStatic(SecurityUtils.class)) {
                        securityUtilsMock.when(SecurityUtils::getAuthenticatedUserId).thenReturn(testUserId);

                        Page<ExpenseClaimSummaryDTO> page = new PageImpl<>(Collections.emptyList(),
                                        PageRequest.of(0, 100), 0);

                        when(expenseClaimService.getMyClaimsPage(eq(testUserId), any(ExpenseClaimSearchCriteria.class),
                                        any(Pageable.class)))
                                        .thenReturn(page);

                        mockMvc.perform(get("/claims/my")
                                        .param("size", "200")
                                        .with(csrf()))
                                        .andExpect(status().isOk());

                        verify(expenseClaimService, times(1))
                                        .getMyClaimsPage(eq(testUserId), any(ExpenseClaimSearchCriteria.class),
                                                        argThat(pageable -> pageable.getPageSize() == 100));
                }
        }

        @Test
        @WithMockUser(username = "employee@test.com", roles = "EMPLOYEE")
        @DisplayName("GET /claims/my - Should handle negative page number")
        void testGetMyClaims_NegativePageNumber() throws Exception {
                try (MockedStatic<SecurityUtils> securityUtilsMock = Mockito.mockStatic(SecurityUtils.class)) {
                        securityUtilsMock.when(SecurityUtils::getAuthenticatedUserId).thenReturn(testUserId);

                        Page<ExpenseClaimSummaryDTO> page = new PageImpl<>(Collections.emptyList(),
                                        PageRequest.of(0, 20), 0);

                        when(expenseClaimService.getMyClaimsPage(eq(testUserId), any(ExpenseClaimSearchCriteria.class),
                                        any(Pageable.class)))
                                        .thenReturn(page);

                        mockMvc.perform(get("/claims/my")
                                        .param("page", "-5")
                                        .with(csrf()))
                                        .andExpect(status().isOk());

                        // Should be clamped to 0
                        verify(expenseClaimService, times(1))
                                        .getMyClaimsPage(eq(testUserId), any(ExpenseClaimSearchCriteria.class),
                                                        argThat(pageable -> pageable.getPageNumber() == 0));
                }
        }

        @Test
        @WithMockUser(username = "employee@test.com", roles = "EMPLOYEE")
        @DisplayName("GET /claims/my - Should handle size less than 1")
        void testGetMyClaims_SizeLessThanOne() throws Exception {
                try (MockedStatic<SecurityUtils> securityUtilsMock = Mockito.mockStatic(SecurityUtils.class)) {
                        securityUtilsMock.when(SecurityUtils::getAuthenticatedUserId).thenReturn(testUserId);

                        Page<ExpenseClaimSummaryDTO> page = new PageImpl<>(Collections.emptyList(),
                                        PageRequest.of(0, 1), 0);

                        when(expenseClaimService.getMyClaimsPage(eq(testUserId), any(ExpenseClaimSearchCriteria.class),
                                        any(Pageable.class)))
                                        .thenReturn(page);

                        mockMvc.perform(get("/claims/my")
                                        .param("size", "0")
                                        .with(csrf()))
                                        .andExpect(status().isOk());

                        // Should be clamped to 1
                        verify(expenseClaimService, times(1))
                                        .getMyClaimsPage(eq(testUserId), any(ExpenseClaimSearchCriteria.class),
                                                        argThat(pageable -> pageable.getPageSize() == 1));
                }
        }
}
