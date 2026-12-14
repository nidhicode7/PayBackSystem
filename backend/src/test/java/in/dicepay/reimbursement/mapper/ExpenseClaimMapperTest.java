package in.dicepay.reimbursement.mapper;

import in.dicepay.reimbursement.dto.*;
import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.enums.ExpenseCategory;
import in.dicepay.reimbursement.model.ExpenseClaim;
import in.dicepay.reimbursement.model.ExpenseClaimSummary;
import in.dicepay.reimbursement.model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@DisplayName("ExpenseClaimMapper Tests")
class ExpenseClaimMapperTest {

    private final ExpenseClaimMapper mapper = new ExpenseClaimMapper();

    private User createUser() {
        return User.builder()
                .id(UUID.randomUUID())
                .name("John Doe")
                .email("john@test.com")
                .build();
    }

    private ExpenseClaim createClaim(User user) {
        return ExpenseClaim.builder()
                .id(UUID.randomUUID())
                .user(user)
                .title("Travel Expense")
                .expenseType(ExpenseCategory.TRAVEL)
                .amount(new BigDecimal("5000.00"))
                .description("Business trip to Mumbai")
                .expenseDate(LocalDate.of(2024, 1, 15))
                .receiptPath("/uploads/receipt.jpg")
                .status(ClaimStatus.PENDING)
                .createdAt(OffsetDateTime.now())
                .updatedAt(OffsetDateTime.now())
                .build();
    }

    @Test @DisplayName("toEntity - Maps all fields")
    void testToEntity() {
        User user = createUser();
        ExpenseClaimRequestDTO dto = ExpenseClaimRequestDTO.builder()
                .title("Meals Expense")
                .expenseType(ExpenseCategory.MEALS)
                .amount(new BigDecimal("500.00"))
                .description("Team lunch")
                .expenseDate(LocalDate.of(2024, 2, 1))
                .build();

        ExpenseClaim claim = mapper.toEntity(dto, user, "/uploads/food.jpg");

        assertThat(claim.getUser()).isEqualTo(user);
        assertThat(claim.getTitle()).isEqualTo("Meals Expense");
        assertThat(claim.getExpenseType()).isEqualTo(ExpenseCategory.MEALS);
        assertThat(claim.getAmount()).isEqualByComparingTo("500.00");
        assertThat(claim.getDescription()).isEqualTo("Team lunch");
        assertThat(claim.getExpenseDate()).isEqualTo(LocalDate.of(2024, 2, 1));
        assertThat(claim.getReceiptPath()).isEqualTo("/uploads/food.jpg");
        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.PENDING);
    }

    @Test @DisplayName("toResponseDTO - Maps all fields including reviewedBy")
    void testToResponseDTO_AllFields() {
        User user = createUser();
        User reviewer = User.builder().id(UUID.randomUUID()).name("Admin").build();
        ExpenseClaim claim = createClaim(user);
        claim.setReviewedBy(reviewer);
        claim.setReviewedAt(OffsetDateTime.now());
        claim.setAdminComment("Approved");
        claim.setBlocked(false);

        ExpenseClaimResponseDTO dto = mapper.toResponseDTO(claim);

        assertThat(dto.getId()).isEqualTo(claim.getId());
        assertThat(dto.getUserId()).isEqualTo(user.getId());
        assertThat(dto.getUserName()).isEqualTo("John Doe");
        assertThat(dto.getTitle()).isEqualTo("Travel Expense");
        assertThat(dto.getExpenseType()).isEqualTo(ExpenseCategory.TRAVEL);
        assertThat(dto.getAmount()).isEqualByComparingTo("5000.00");
        assertThat(dto.getReceiptUrl()).isEqualTo("/uploads/receipt.jpg");
        assertThat(dto.getStatus()).isEqualTo(ClaimStatus.PENDING);
        assertThat(dto.getReviewedBy()).isEqualTo(reviewer.getId());
        assertThat(dto.getReviewedByName()).isEqualTo("Admin");
        assertThat(dto.getAdminComment()).isEqualTo("Approved");
        assertThat(dto.isBlocked()).isFalse();
    }

    @Test @DisplayName("toResponseDTO - Null user")
    void testToResponseDTO_NullUser() {
        ExpenseClaim claim = ExpenseClaim.builder()
                .id(UUID.randomUUID())
                .user(null)
                .title("Test")
                .status(ClaimStatus.PENDING)
                .build();

        ExpenseClaimResponseDTO dto = mapper.toResponseDTO(claim);

        assertThat(dto.getUserId()).isNull();
        assertThat(dto.getUserName()).isNull();
    }

    @Test @DisplayName("toResponseDTO - Null reviewedBy")
    void testToResponseDTO_NullReviewedBy() {
        User user = createUser();
        ExpenseClaim claim = createClaim(user);
        claim.setReviewedBy(null);

        ExpenseClaimResponseDTO dto = mapper.toResponseDTO(claim);

        assertThat(dto.getReviewedBy()).isNull();
        assertThat(dto.getReviewedByName()).isNull();
    }

    @Test @DisplayName("toResponseDTO - Receipt path without leading slash adds one")
    void testToResponseDTO_ReceiptPathNoSlash() {
        User user = createUser();
        ExpenseClaim claim = createClaim(user);
        claim.setReceiptPath("uploads/receipt.jpg");

        ExpenseClaimResponseDTO dto = mapper.toResponseDTO(claim);

        assertThat(dto.getReceiptUrl()).isEqualTo("/uploads/receipt.jpg");
    }

    @Test @DisplayName("toResponseDTO - Null receipt path")
    void testToResponseDTO_NullReceiptPath() {
        User user = createUser();
        ExpenseClaim claim = createClaim(user);
        claim.setReceiptPath(null);

        ExpenseClaimResponseDTO dto = mapper.toResponseDTO(claim);

        assertThat(dto.getReceiptUrl()).isNull();
    }

    @Test @DisplayName("toResponseDTO - Blank receipt path")
    void testToResponseDTO_BlankReceiptPath() {
        User user = createUser();
        ExpenseClaim claim = createClaim(user);
        claim.setReceiptPath("   ");

        ExpenseClaimResponseDTO dto = mapper.toResponseDTO(claim);

        assertThat(dto.getReceiptUrl()).isNull();
    }

    @Test @DisplayName("toEmployeeResponseDTO - Hides admin comment for PENDING")
    void testToEmployeeResponseDTO_PendingHidesComment() {
        User user = createUser();
        ExpenseClaim claim = createClaim(user);
        claim.setStatus(ClaimStatus.PENDING);
        claim.setAdminComment("Internal note");

        ExpenseClaimResponseDTO dto = mapper.toEmployeeResponseDTO(claim);

        assertThat(dto.getAdminComment()).isNull();
    }

    @Test @DisplayName("toEmployeeResponseDTO - Shows admin comment for APPROVED")
    void testToEmployeeResponseDTO_ApprovedShowsComment() {
        User user = createUser();
        ExpenseClaim claim = createClaim(user);
        claim.setStatus(ClaimStatus.APPROVED);
        claim.setAdminComment("Looks good");

        ExpenseClaimResponseDTO dto = mapper.toEmployeeResponseDTO(claim);

        assertThat(dto.getAdminComment()).isEqualTo("Looks good");
    }

    @Test @DisplayName("toEmployeeResponseDTO - Shows admin comment for REJECTED")
    void testToEmployeeResponseDTO_RejectedShowsComment() {
        User user = createUser();
        ExpenseClaim claim = createClaim(user);
        claim.setStatus(ClaimStatus.REJECTED);
        claim.setAdminComment("Insufficient evidence");

        ExpenseClaimResponseDTO dto = mapper.toEmployeeResponseDTO(claim);

        assertThat(dto.getAdminComment()).isEqualTo("Insufficient evidence");
    }

    @Test @DisplayName("toSummaryDTO - Maps all fields")
    void testToSummaryDTO() {
        UUID summaryId = UUID.randomUUID();
        OffsetDateTime createdAt = OffsetDateTime.now();
        ExpenseClaimSummary summary = new ExpenseClaimSummary(
                summaryId, "Summary Claim", ExpenseCategory.MEALS,
                new BigDecimal("1500.00"), LocalDate.of(2024, 3, 1),
                ClaimStatus.APPROVED, createdAt, "AI generated summary");

        ExpenseClaimSummaryDTO dto = mapper.toSummaryDTO(summary);

        assertThat(dto.getId()).isEqualTo(summaryId);
        assertThat(dto.getTitle()).isEqualTo("Summary Claim");
        assertThat(dto.getExpenseType()).isEqualTo(ExpenseCategory.MEALS);
        assertThat(dto.getAmount()).isEqualByComparingTo("1500.00");
        assertThat(dto.getSummary()).isEqualTo("AI generated summary");
    }

    @Test @DisplayName("toDashboardStatsDTO - Maps aggregate row")
    void testToDashboardStatsDTO() {
        Object[] row = {10L, 3L, 5L, 2L, 0L, new BigDecimal("50000.00")};

        DashboardStatsDTO dto = mapper.toDashboardStatsDTO(row);

        assertThat(dto.getTotal()).isEqualTo(10L);
        assertThat(dto.getPending()).isEqualTo(3L);
        assertThat(dto.getApproved()).isEqualTo(5L);
        assertThat(dto.getRejected()).isEqualTo(2L);
        assertThat(dto.getRequestForReopening()).isEqualTo(0L);
        assertThat(dto.getTotalAmount()).isEqualByComparingTo("50000.00");
    }

    @Test @DisplayName("toDashboardStatsDTO - Null amount defaults to zero")
    void testToDashboardStatsDTO_NullAmount() {
        Object[] row = {0L, 0L, 0L, 0L, 0L, null};

        DashboardStatsDTO dto = mapper.toDashboardStatsDTO(row);

        assertThat(dto.getTotalAmount()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test @DisplayName("toDashboardStatsDTO - String amount is parsed")
    void testToDashboardStatsDTO_StringAmount() {
        Object[] row = {1L, 0L, 1L, 0L, 0L, "25000.50"};

        DashboardStatsDTO dto = mapper.toDashboardStatsDTO(row);

        assertThat(dto.getTotalAmount()).isEqualByComparingTo("25000.50");
    }

    @Test @DisplayName("toDashboardStatsDTO - Null count values default to 0")
    void testToDashboardStatsDTO_NullCounts() {
        Object[] row = {null, null, null, null, null, BigDecimal.ZERO};

        DashboardStatsDTO dto = mapper.toDashboardStatsDTO(row);

        assertThat(dto.getTotal()).isEqualTo(0L);
        assertThat(dto.getPending()).isEqualTo(0L);
    }

    @Test @DisplayName("toWeeklyStatsDTO - Maps all 7 days")
    void testToWeeklyStatsDTO() {
        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{1, 5L}); // Mon
        rows.add(new Object[]{2, 3L}); // Tue
        rows.add(new Object[]{3, 8L}); // Wed
        rows.add(new Object[]{4, 2L}); // Thu
        rows.add(new Object[]{5, 6L}); // Fri
        rows.add(new Object[]{6, 1L}); // Sat
        rows.add(new Object[]{7, 0L}); // Sun

        WeeklyClaimStatsDTO dto = mapper.toWeeklyStatsDTO(rows);

        assertThat(dto.getData()).hasSize(7);
        assertThat(dto.getData().get(0).getDay()).isEqualTo("Mon");
        assertThat(dto.getData().get(0).getClaims()).isEqualTo(5L);
        assertThat(dto.getData().get(6).getDay()).isEqualTo("Sun");
        assertThat(dto.getData().get(6).getClaims()).isEqualTo(0L);
    }

    @Test @DisplayName("toWeeklyStatsDTO - Empty rows produce zero-filled data")
    void testToWeeklyStatsDTO_EmptyRows() {
        List<Object[]> rows = new ArrayList<>();

        WeeklyClaimStatsDTO dto = mapper.toWeeklyStatsDTO(rows);

        assertThat(dto.getData()).hasSize(7);
        dto.getData().forEach(d -> assertThat(d.getClaims()).isEqualTo(0L));
    }
}
