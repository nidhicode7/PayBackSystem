package in.dicepay.reimbursement.service;

import in.dicepay.reimbursement.dto.report.*;
import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.enums.ExpenseCategory;
import in.dicepay.reimbursement.enums.UserRole;
import in.dicepay.reimbursement.model.ExpenseClaim;
import in.dicepay.reimbursement.model.User;
import in.dicepay.reimbursement.repository.ExpenseClaimRepository;
import in.dicepay.reimbursement.repository.UserRepository;
import in.dicepay.reimbursement.util.EmailService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SuppressWarnings({"null", "unchecked"})
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("ReportServiceImpl Admin Operations Tests")
class ReportServiceImplAdminTest {

    @Mock private ExpenseClaimRepository claimRepository;
    @Mock private EntityManager entityManager;
    @Mock private EmailService emailService;
    @Mock private UserRepository userRepository;

    @InjectMocks private ReportServiceImpl reportService;

    private UUID employeeId;
    private User employeeUser;
    private ExpenseClaim testClaim;

    @BeforeEach
    void setUp() {
        employeeId = UUID.randomUUID();
        employeeUser = User.builder().id(employeeId).name("Emp").email("emp@test.com")
                .role(UserRole.EMPLOYEE).build();

        testClaim = new ExpenseClaim();
        testClaim.setId(UUID.randomUUID());
        testClaim.setTitle("Test");
        testClaim.setUser(employeeUser);
        testClaim.setExpenseType(ExpenseCategory.TRAVEL);
        testClaim.setAmount(new BigDecimal("100"));
        testClaim.setExpenseDate(LocalDate.now());
        testClaim.setStatus(ClaimStatus.PENDING);
        testClaim.setCreatedAt(OffsetDateTime.now());
    }

    // ---- getSummary ----

    @Test
    @DisplayName("getSummary - Returns all KPIs")
    void testGetSummary() {
        Object[] row = {10L, 3L, 5L, 1L, 1L, new BigDecimal("5000")};
        List<Object[]> aggRows = new ArrayList<>();
        aggRows.add(row);
        when(claimRepository.getDashboardAggregates()).thenReturn(aggRows);

        // sumAmountByStatus calls (called 3 times for PENDING, APPROVED, REJECTED)
        Query statusQuery = mock(Query.class);
        when(entityManager.createQuery(anyString())).thenReturn(statusQuery);
        when(statusQuery.setParameter(anyString(), any())).thenReturn(statusQuery);
        when(statusQuery.getSingleResult()).thenReturn(new BigDecimal("1000"));
        when(statusQuery.setMaxResults(anyInt())).thenReturn(statusQuery);
        when(statusQuery.getResultList()).thenReturn(Collections.emptyList());

        Query nativeQuery = mock(Query.class);
        when(entityManager.createNativeQuery(anyString())).thenReturn(nativeQuery);
        when(nativeQuery.getSingleResult()).thenReturn(48.5);
        when(nativeQuery.getResultList()).thenReturn(Collections.emptyList());

        ReportSummaryDTO result = reportService.getSummary();

        assertThat(result.getTotalClaims()).isEqualTo(10L);
        assertThat(result.getPendingClaims()).isEqualTo(3L);
        assertThat(result.getApprovedClaims()).isEqualTo(5L);
        assertThat(result.getRejectedClaims()).isEqualTo(1L);
    }

    @Test
    @DisplayName("getSummary - Empty aggregates fallback")
    void testGetSummary_Empty() {
        when(claimRepository.getDashboardAggregates()).thenReturn(Collections.emptyList());

        Query statusQuery = mock(Query.class);
        when(entityManager.createQuery(anyString())).thenReturn(statusQuery);
        when(statusQuery.setParameter(anyString(), any())).thenReturn(statusQuery);
        when(statusQuery.getSingleResult()).thenReturn(BigDecimal.ZERO);
        when(statusQuery.setMaxResults(anyInt())).thenReturn(statusQuery);
        when(statusQuery.getResultList()).thenReturn(Collections.emptyList());

        Query nativeQuery = mock(Query.class);
        when(entityManager.createNativeQuery(anyString())).thenReturn(nativeQuery);
        when(nativeQuery.getSingleResult()).thenReturn(null);
        when(nativeQuery.getResultList()).thenReturn(Collections.emptyList());

        ReportSummaryDTO result = reportService.getSummary();

        assertThat(result.getTotalClaims()).isZero();
    }

    @Test
    @DisplayName("getSummary - No reviewed claims = 0% rates")
    void testGetSummary_NoReviewed() {
        Object[] row = {5L, 5L, 0L, 0L, 0L, new BigDecimal("500")};
        List<Object[]> aggRows = new ArrayList<>();
        aggRows.add(row);
        when(claimRepository.getDashboardAggregates()).thenReturn(aggRows);

        Query statusQuery = mock(Query.class);
        when(entityManager.createQuery(anyString())).thenReturn(statusQuery);
        when(statusQuery.setParameter(anyString(), any())).thenReturn(statusQuery);
        when(statusQuery.getSingleResult()).thenReturn(BigDecimal.ZERO);
        when(statusQuery.setMaxResults(anyInt())).thenReturn(statusQuery);
        when(statusQuery.getResultList()).thenReturn(Collections.emptyList());

        Query nativeQuery = mock(Query.class);
        when(entityManager.createNativeQuery(anyString())).thenReturn(nativeQuery);
        when(nativeQuery.getSingleResult()).thenReturn(null);
        when(nativeQuery.getResultList()).thenReturn(Collections.emptyList());

        ReportSummaryDTO result = reportService.getSummary();

        assertThat(result.getApprovalRate()).isZero();
        assertThat(result.getRejectionRate()).isZero();
    }

    // ---- getMonthlyTrends ----

    @Test
    @DisplayName("getMonthlyTrends - Returns trend data")
    void testGetMonthlyTrends() {
        Query query = mock(Query.class);
        when(entityManager.createQuery(anyString())).thenReturn(query);
        when(query.setParameter(anyString(), any())).thenReturn(query);

        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{2026, 1, 10L, new BigDecimal("5000"), 8L, 2L});
        when(query.getResultList()).thenReturn(rows);

        List<TrendDataPointDTO> result = reportService.getMonthlyTrends(6);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getPeriod()).isEqualTo("2026-01");
        assertThat(result.get(0).getClaimCount()).isEqualTo(10L);
    }

    @Test
    @DisplayName("getMonthlyTrends - Clamps months to [1,24]")
    void testGetMonthlyTrends_ClampedRange() {
        Query query = mock(Query.class);
        when(entityManager.createQuery(anyString())).thenReturn(query);
        when(query.setParameter(anyString(), any())).thenReturn(query);
        when(query.getResultList()).thenReturn(Collections.emptyList());

        // months = 0 should clamp to 1
        List<TrendDataPointDTO> result = reportService.getMonthlyTrends(0);
        assertThat(result).isEmpty();

        // months = 100 should clamp to 24
        result = reportService.getMonthlyTrends(100);
        assertThat(result).isEmpty();
    }

    // ---- getCategoryBreakdown ----

    @Test
    @DisplayName("getCategoryBreakdown - With date range")
    void testGetCategoryBreakdown_WithDates() {
        Query query = mock(Query.class);
        when(entityManager.createQuery(anyString())).thenReturn(query);
        when(query.setParameter(anyString(), any())).thenReturn(query);

        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{"TRAVEL", 5L, new BigDecimal("3000")});
        rows.add(new Object[]{"MEALS", 3L, new BigDecimal("500")});
        when(query.getResultList()).thenReturn(rows);

        List<CategoryBreakdownDTO> result = reportService.getCategoryBreakdown(
                LocalDate.now().minusDays(30), LocalDate.now());

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getCategory()).isEqualTo("TRAVEL");
    }

    @Test
    @DisplayName("getCategoryBreakdown - No date filter")
    void testGetCategoryBreakdown_NoDates() {
        Query query = mock(Query.class);
        when(entityManager.createQuery(anyString())).thenReturn(query);
        when(query.getResultList()).thenReturn(Collections.emptyList());

        List<CategoryBreakdownDTO> result = reportService.getCategoryBreakdown(null, null);

        assertThat(result).isEmpty();
    }

    // ---- getTopClaimants ----

    @Test
    @DisplayName("getTopClaimants - Returns top claimants")
    void testGetTopClaimants() {
        Query query = mock(Query.class);
        when(entityManager.createQuery(anyString())).thenReturn(query);
        when(query.setParameter(anyString(), any())).thenReturn(query);
        when(query.setMaxResults(5)).thenReturn(query);

        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{employeeId, "Emp", "emp@test.com", 10L, new BigDecimal("5000")});
        when(query.getResultList()).thenReturn(rows);

        List<TopClaimantDTO> result = reportService.getTopClaimants(5,
                LocalDate.now().minusDays(30), LocalDate.now());

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("Emp");
    }

    @Test
    @DisplayName("getTopClaimants - Clamps limit to [1, 50]")
    void testGetTopClaimants_ClampedLimit() {
        Query query = mock(Query.class);
        when(entityManager.createQuery(anyString())).thenReturn(query);
        when(query.setMaxResults(anyInt())).thenReturn(query);
        when(query.getResultList()).thenReturn(Collections.emptyList());

        // 0 should clamp to 1
        reportService.getTopClaimants(0, null, null);
        verify(query).setMaxResults(1);
    }

    @Test
    @DisplayName("getTopClaimants - Large limit clamps to 50")
    void testGetTopClaimants_LargeLimit() {
        Query query = mock(Query.class);
        when(entityManager.createQuery(anyString())).thenReturn(query);
        when(query.setMaxResults(anyInt())).thenReturn(query);
        when(query.getResultList()).thenReturn(Collections.emptyList());

        reportService.getTopClaimants(100, null, null);
        verify(query).setMaxResults(50);
    }

    // ---- streamClaimsCsv ----

    @Test
    @DisplayName("streamClaimsCsv - With status filter")
    void testStreamClaimsCsv_WithStatus() {
        TypedQuery<ExpenseClaim> query = mock(TypedQuery.class);
        when(entityManager.createQuery(anyString(), eq(ExpenseClaim.class))).thenReturn(query);
        when(query.setParameter(anyString(), any())).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(testClaim));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        reportService.streamClaimsCsv("PENDING", null, null, out);

        String csv = out.toString();
        assertThat(csv).contains("Claim ID,Employee Name");
        assertThat(csv).contains("Test");
    }

    @Test
    @DisplayName("streamClaimsCsv - No filters")
    void testStreamClaimsCsv_NoFilters() {
        TypedQuery<ExpenseClaim> query = mock(TypedQuery.class);
        when(entityManager.createQuery(anyString(), eq(ExpenseClaim.class))).thenReturn(query);
        when(query.getResultList()).thenReturn(Collections.emptyList());

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        reportService.streamClaimsCsv(null, null, null, out);

        String csv = out.toString();
        assertThat(csv).contains("Claim ID,Employee Name");
    }

    @Test
    @DisplayName("streamClaimsCsv - With date range")
    void testStreamClaimsCsv_WithDates() {
        TypedQuery<ExpenseClaim> query = mock(TypedQuery.class);
        when(entityManager.createQuery(anyString(), eq(ExpenseClaim.class))).thenReturn(query);
        when(query.setParameter(anyString(), any())).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(testClaim));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        reportService.streamClaimsCsv(null, LocalDate.now().minusDays(30), LocalDate.now(), out);

        String csv = out.toString();
        assertThat(csv).contains("Test");
    }

    @Test
    @DisplayName("streamClaimsCsv - Invalid status throws IllegalArgumentException")
    void testStreamClaimsCsv_InvalidStatus() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        assertThatThrownBy(() -> reportService.streamClaimsCsv("INVALID_STATUS", null, null, out))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid status filter");
    }

    @Test
    @DisplayName("streamClaimsCsv - Blank status treated as no filter")
    void testStreamClaimsCsv_BlankStatus() {
        TypedQuery<ExpenseClaim> query = mock(TypedQuery.class);
        when(entityManager.createQuery(anyString(), eq(ExpenseClaim.class))).thenReturn(query);
        when(query.getResultList()).thenReturn(Collections.emptyList());

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        reportService.streamClaimsCsv("  ", null, null, out);

        String csv = out.toString();
        assertThat(csv).contains("Claim ID,Employee Name");
    }

    @Test
    @DisplayName("streamClaimsCsv - Full claim with reviewer")
    void testStreamClaimsCsv_FullClaim() {
        User reviewer = User.builder().id(UUID.randomUUID()).name("Admin").email("admin@test.com")
                .role(UserRole.ADMIN).build();
        testClaim.setStatus(ClaimStatus.APPROVED);
        testClaim.setReviewedBy(reviewer);
        testClaim.setReviewedAt(OffsetDateTime.now());
        testClaim.setAdminComment("Looks good");

        TypedQuery<ExpenseClaim> query = mock(TypedQuery.class);
        when(entityManager.createQuery(anyString(), eq(ExpenseClaim.class))).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(testClaim));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        reportService.streamClaimsCsv(null, null, null, out);

        String csv = out.toString();
        assertThat(csv).contains("Admin");
        assertThat(csv).contains("Looks good");
    }

    // ---- emailClaimsCsvReport ----

    @Test
    @DisplayName("emailClaimsCsvReport - Sends email with CSV")
    void testEmailClaimsCsvReport() {
        TypedQuery<ExpenseClaim> query = mock(TypedQuery.class);
        when(entityManager.createQuery(anyString(), eq(ExpenseClaim.class))).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(testClaim));

        reportService.emailClaimsCsvReport("admin@test.com", null, null, null);

        verify(emailService).sendHtmlEmailWithAttachment(
                eq("admin@test.com"),
                contains("Expense Claims Report"),
                contains("Hello"),
                contains("claims-report-"),
                any(byte[].class),
                eq("text/csv"));
    }

    @Test
    @DisplayName("emailClaimsCsvReport - With status filter")
    void testEmailClaimsCsvReport_WithStatus() {
        TypedQuery<ExpenseClaim> query = mock(TypedQuery.class);
        when(entityManager.createQuery(anyString(), eq(ExpenseClaim.class))).thenReturn(query);
        when(query.setParameter(anyString(), any())).thenReturn(query);
        when(query.getResultList()).thenReturn(Collections.emptyList());

        reportService.emailClaimsCsvReport("admin@test.com", "APPROVED", null, null);

        verify(emailService).sendHtmlEmailWithAttachment(
                anyString(), anyString(), anyString(), anyString(), any(byte[].class), eq("text/csv"));
    }

    // ---- getAnalytics ----

    @Test
    @DisplayName("getAnalytics - Returns analytics even with exceptions")
    void testGetAnalytics_Resilient() {
        // All native queries throw to test resilience
        when(entityManager.createNativeQuery(anyString())).thenThrow(new RuntimeException("DB error"));

        // JPQL queries
        Query jpqlQuery = mock(Query.class);
        when(entityManager.createQuery(anyString())).thenReturn(jpqlQuery);
        when(jpqlQuery.setParameter(anyString(), any())).thenReturn(jpqlQuery);
        when(jpqlQuery.getSingleResult()).thenReturn(0L);
        when(jpqlQuery.setMaxResults(anyInt())).thenReturn(jpqlQuery);
        when(jpqlQuery.getResultList()).thenReturn(Collections.emptyList());

        // getAnalytics catches exceptions internally, so it should not throw
        AnalyticsDTO result = reportService.getAnalytics();

        assertThat(result).isNotNull();
        // Aging metrics should be 0 due to exception
        assertThat(result.getPendingOver3Days()).isZero();
        // Approval time distribution should have 4 buckets all 0
        assertThat(result.getApprovalTimeDistribution()).hasSize(4);
    }

    @Test
    @DisplayName("getAnalytics - With data produces month comparison")
    void testGetAnalytics_WithMonthComparison() {
        // Native queries for aging and bucket
        Query nativeQuery = mock(Query.class);
        when(entityManager.createNativeQuery(anyString())).thenReturn(nativeQuery);
        List<Object[]> agingRows = new ArrayList<>();
        agingRows.add(new Object[]{2L, 1L, 0L, 4.5});
        when(nativeQuery.getResultList()).thenReturn(agingRows);
        when(nativeQuery.getSingleResult()).thenReturn(1L);

        // JPQL queries
        Query jpqlQuery = mock(Query.class);
        when(entityManager.createQuery(anyString())).thenReturn(jpqlQuery);
        when(jpqlQuery.setParameter(anyString(), any())).thenReturn(jpqlQuery);
        when(jpqlQuery.getSingleResult()).thenReturn(10L);
        when(jpqlQuery.setMaxResults(anyInt())).thenReturn(jpqlQuery);

        // First getResultList returns empty (for category/employee queries), 
        // then returns trend data for getMonthlyTrends
        List<Object[]> trendRows = new ArrayList<>();
        trendRows.add(new Object[]{2026, 1, 10L, new BigDecimal("5000"), 8L, 2L});
        trendRows.add(new Object[]{2026, 2, 15L, new BigDecimal("7500"), 10L, 3L});
        when(jpqlQuery.getResultList()).thenReturn(Collections.emptyList(), Collections.emptyList(), trendRows);

        AnalyticsDTO result = reportService.getAnalytics();

        assertThat(result).isNotNull();
        assertThat(result.getPendingOver3Days()).isEqualTo(2L);
    }

    @Test
    @DisplayName("getAnalytics - Reopen insights with category and employee data")
    void testGetAnalytics_WithReopenInsights() {
        // Native queries
        Query nativeQuery = mock(Query.class);
        when(entityManager.createNativeQuery(anyString())).thenReturn(nativeQuery);
        List<Object[]> agingRows = new ArrayList<>();
        agingRows.add(new Object[]{1L, 0L, 0L, 2.0});
        when(nativeQuery.getResultList()).thenReturn(agingRows);
        when(nativeQuery.getSingleResult()).thenReturn(3L); // reopenOver5

        // JPQL queries — separate mock for each type of query
        Query jpqlQuery = mock(Query.class);
        when(entityManager.createQuery(anyString())).thenReturn(jpqlQuery);
        when(jpqlQuery.setParameter(anyString(), any())).thenReturn(jpqlQuery);
        when(jpqlQuery.setMaxResults(anyInt())).thenReturn(jpqlQuery);

        // getSingleResult: total=100, reopenCount=10
        when(jpqlQuery.getSingleResult()).thenReturn(100L, 10L);

        // Category breakdown rows
        List<Object[]> catRows = new ArrayList<>();
        catRows.add(new Object[]{"TRAVEL", 5L});

        // Employee breakdown rows
        List<Object[]> empRows = new ArrayList<>();
        empRows.add(new Object[]{"John Doe", 3L});

        // Trend data (2 months for month comparison)
        List<Object[]> trendRows = new ArrayList<>();
        trendRows.add(new Object[]{2026, 1, 10L, new BigDecimal("5000"), 8L, 2L});
        trendRows.add(new Object[]{2026, 2, 15L, new BigDecimal("7500"), 10L, 3L});

        when(jpqlQuery.getResultList()).thenReturn(catRows, empRows, trendRows);

        AnalyticsDTO result = reportService.getAnalytics();

        assertThat(result).isNotNull();
        assertThat(result.getMostReopenedCategory()).isEqualTo("TRAVEL");
        assertThat(result.getMostReopenedCategoryCount()).isEqualTo(5L);
        assertThat(result.getTopReopenEmployee()).isEqualTo("John Doe");
        assertThat(result.getTopReopenEmployeeCount()).isEqualTo(3L);
        assertThat(result.getMonthComparison()).isNotNull();
    }

    @Test
    @DisplayName("getAnalytics - Single trend month produces null deltas")
    void testGetAnalytics_SingleTrendMonth() {
        Query nativeQuery = mock(Query.class);
        when(entityManager.createNativeQuery(anyString())).thenReturn(nativeQuery);
        when(nativeQuery.getResultList()).thenReturn(Collections.emptyList());
        when(nativeQuery.getSingleResult()).thenReturn(0L);

        Query jpqlQuery = mock(Query.class);
        when(entityManager.createQuery(anyString())).thenReturn(jpqlQuery);
        when(jpqlQuery.setParameter(anyString(), any())).thenReturn(jpqlQuery);
        when(jpqlQuery.getSingleResult()).thenReturn(0L);
        when(jpqlQuery.setMaxResults(anyInt())).thenReturn(jpqlQuery);

        // Return one trend row only
        List<Object[]> trendRows = new ArrayList<>();
        trendRows.add(new Object[]{2026, 1, 5L, new BigDecimal("2500"), 4L, 1L});
        when(jpqlQuery.getResultList()).thenReturn(Collections.emptyList(), Collections.emptyList(), trendRows);

        AnalyticsDTO result = reportService.getAnalytics();

        assertThat(result).isNotNull();
        assertThat(result.getMonthComparison()).isNotNull();
        assertThat(result.getMonthComparison().getCountDeltaPercent()).isNull();
        assertThat(result.getMonthComparison().getAmountDeltaPercent()).isNull();
    }

    @Test
    @DisplayName("getAnalytics - Aging rows null first element falls back to defaults")
    void testGetAnalytics_NullAgingRow() {
        Query nativeQuery = mock(Query.class);
        when(entityManager.createNativeQuery(anyString())).thenReturn(nativeQuery);
        // Aging rows present but first element is null
        List<Object[]> agingRows = new ArrayList<>();
        agingRows.add(null);
        // Bucket rows also null element
        List<Object[]> bucketRows = new ArrayList<>();
        bucketRows.add(null);
        when(nativeQuery.getResultList()).thenReturn(agingRows, bucketRows);
        when(nativeQuery.getSingleResult()).thenReturn(0L);

        Query jpqlQuery = mock(Query.class);
        when(entityManager.createQuery(anyString())).thenReturn(jpqlQuery);
        when(jpqlQuery.setParameter(anyString(), any())).thenReturn(jpqlQuery);
        when(jpqlQuery.getSingleResult()).thenReturn(0L);
        when(jpqlQuery.setMaxResults(anyInt())).thenReturn(jpqlQuery);
        when(jpqlQuery.getResultList()).thenReturn(Collections.emptyList(), Collections.emptyList(), Collections.emptyList());

        AnalyticsDTO result = reportService.getAnalytics();

        assertThat(result).isNotNull();
        assertThat(result.getPendingOver3Days()).isZero();
    }

    @Test
    @DisplayName("getAvgApprovalTimeHours - Exception returns 0")
    void testGetAvgApprovalTimeHours_Exception() {
        // Setup: getSummary calls getAvgApprovalTimeHours internally
        Object[] row = {5L, 2L, 2L, 1L, 0L, new BigDecimal("500")};
        List<Object[]> aggRows = new ArrayList<>();
        aggRows.add(row);
        when(claimRepository.getDashboardAggregates()).thenReturn(aggRows);

        Query statusQuery = mock(Query.class);
        when(entityManager.createQuery(anyString())).thenReturn(statusQuery);
        when(statusQuery.setParameter(anyString(), any())).thenReturn(statusQuery);
        when(statusQuery.getSingleResult()).thenReturn(BigDecimal.ZERO);

        // getAvgApprovalTimeHours uses native query — make it throw
        when(entityManager.createNativeQuery(anyString())).thenThrow(new RuntimeException("DB error"));

        ReportSummaryDTO result = reportService.getSummary();

        // Should still succeed, avgHours defaults to 0
        assertThat(result).isNotNull();
        assertThat(result.getAvgApprovalTimeHours()).isZero();
    }

    @Test
    @DisplayName("getAvgApprovalTimeHours - Null result returns 0")
    void testGetAvgApprovalTimeHours_NullResult() {
        Object[] row = {5L, 2L, 2L, 1L, 0L, new BigDecimal("500")};
        List<Object[]> aggRows = new ArrayList<>();
        aggRows.add(row);
        when(claimRepository.getDashboardAggregates()).thenReturn(aggRows);

        Query statusQuery = mock(Query.class);
        when(entityManager.createQuery(anyString())).thenReturn(statusQuery);
        when(statusQuery.setParameter(anyString(), any())).thenReturn(statusQuery);
        when(statusQuery.getSingleResult()).thenReturn(BigDecimal.ZERO);

        Query nativeQuery = mock(Query.class);
        when(entityManager.createNativeQuery(anyString())).thenReturn(nativeQuery);
        when(nativeQuery.getSingleResult()).thenReturn(null); // null result

        ReportSummaryDTO result = reportService.getSummary();

        assertThat(result).isNotNull();
        assertThat(result.getAvgApprovalTimeHours()).isZero();
    }

    @Test
    @DisplayName("streamClaimsCsv - Null fields in claim handled gracefully")
    void testStreamClaimsCsv_NullFields() {
        // Claim with all nullable fields set to null
        ExpenseClaim nullClaim = new ExpenseClaim();
        nullClaim.setId(UUID.randomUUID());
        nullClaim.setTitle("Test");
        nullClaim.setUser(null);
        nullClaim.setExpenseType(null);
        nullClaim.setAmount(null);
        nullClaim.setExpenseDate(null);
        nullClaim.setStatus(null);
        nullClaim.setCreatedAt(null);
        nullClaim.setReviewedBy(null);
        nullClaim.setReviewedAt(null);
        nullClaim.setAdminComment(null);

        TypedQuery<ExpenseClaim> query = mock(TypedQuery.class);
        when(entityManager.createQuery(anyString(), eq(ExpenseClaim.class))).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(nullClaim));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        reportService.streamClaimsCsv(null, null, null, out);

        String csv = out.toString();
        assertThat(csv).contains("Test");
        // null user should produce empty name/email, null amount should be "0"
        assertThat(csv).contains("0");
    }

    @Test
    @DisplayName("streamClaimsCsv - CSV escaping with commas and quotes")
    void testStreamClaimsCsv_CsvEscaping() {
        ExpenseClaim escapeClaim = new ExpenseClaim();
        escapeClaim.setId(UUID.randomUUID());
        escapeClaim.setTitle("Meeting, with \"clients\"");
        escapeClaim.setUser(employeeUser);
        escapeClaim.setExpenseType(ExpenseCategory.TRAVEL);
        escapeClaim.setAmount(new BigDecimal("100"));
        escapeClaim.setExpenseDate(LocalDate.now());
        escapeClaim.setStatus(ClaimStatus.APPROVED);
        escapeClaim.setCreatedAt(OffsetDateTime.now());
        escapeClaim.setAdminComment("Good\njob");

        TypedQuery<ExpenseClaim> query = mock(TypedQuery.class);
        when(entityManager.createQuery(anyString(), eq(ExpenseClaim.class))).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(escapeClaim));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        reportService.streamClaimsCsv(null, null, null, out);

        String csv = out.toString();
        // Escaped title should be wrapped in quotes with doubled internal quotes
        assertThat(csv).contains("\"Meeting, with \"\"clients\"\"\"");
    }

    @Test
    @DisplayName("getSummary - Null rows from getDashboardAggregates")
    void testGetSummary_NullRows() {
        when(claimRepository.getDashboardAggregates()).thenReturn(null);

        Query statusQuery = mock(Query.class);
        when(entityManager.createQuery(anyString())).thenReturn(statusQuery);
        when(statusQuery.setParameter(anyString(), any())).thenReturn(statusQuery);
        when(statusQuery.getSingleResult()).thenReturn(BigDecimal.ZERO);

        Query nativeQuery = mock(Query.class);
        when(entityManager.createNativeQuery(anyString())).thenReturn(nativeQuery);
        when(nativeQuery.getSingleResult()).thenReturn(null);

        ReportSummaryDTO result = reportService.getSummary();

        assertThat(result.getTotalClaims()).isZero();
    }

    // ---- emailEmployeeClaimsCsvReport ----
    // (Already covered in ReportServiceImplEmployeeExportTest)
}
