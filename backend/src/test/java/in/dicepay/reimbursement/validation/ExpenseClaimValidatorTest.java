package in.dicepay.reimbursement.validation;

import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.enums.ExpenseCategory;
import in.dicepay.reimbursement.enums.UserRole;
import in.dicepay.reimbursement.model.ExpenseClaim;
import in.dicepay.reimbursement.model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("ExpenseClaimValidator Tests")
class ExpenseClaimValidatorTest {

    private User employee() {
        return User.builder().id(UUID.randomUUID()).name("Emp").email("emp@test.com")
                .role(UserRole.EMPLOYEE).build();
    }

    private User admin() {
        return User.builder().id(UUID.randomUUID()).name("Admin").email("admin@test.com")
                .role(UserRole.ADMIN).build();
    }

    private ExpenseClaim pendingClaim() {
        ExpenseClaim claim = new ExpenseClaim();
        claim.setUser(employee());
        claim.setTitle("Test");
        claim.setExpenseType(ExpenseCategory.MEALS);
        claim.setAmount(new BigDecimal("100.00"));
        claim.setDescription("Test desc");
        claim.setExpenseDate(LocalDate.now());
        claim.setStatus(ClaimStatus.PENDING);
        return claim;
    }

    @Test
    @DisplayName("Valid PENDING claim - no errors")
    void testValidPendingClaim() {
        List<String> errors = ExpenseClaimValidator.validate(pendingClaim());
        assertThat(errors).isEmpty();
    }

    @Test
    @DisplayName("Null amount produces error")
    void testNullAmount() {
        ExpenseClaim claim = pendingClaim();
        claim.setAmount(null);

        List<String> errors = ExpenseClaimValidator.validate(claim);
        assertThat(errors).containsExactly("Amount must be greater than zero");
    }

    @Test
    @DisplayName("Zero amount produces error")
    void testZeroAmount() {
        ExpenseClaim claim = pendingClaim();
        claim.setAmount(BigDecimal.ZERO);

        List<String> errors = ExpenseClaimValidator.validate(claim);
        assertThat(errors).contains("Amount must be greater than zero");
    }

    @Test
    @DisplayName("Negative amount produces error")
    void testNegativeAmount() {
        ExpenseClaim claim = pendingClaim();
        claim.setAmount(new BigDecimal("-50.00"));

        List<String> errors = ExpenseClaimValidator.validate(claim);
        assertThat(errors).contains("Amount must be greater than zero");
    }

    @Test
    @DisplayName("PENDING with reviewer produces error")
    void testPendingWithReviewer() {
        ExpenseClaim claim = pendingClaim();
        claim.setReviewedBy(admin());

        List<String> errors = ExpenseClaimValidator.validate(claim);
        assertThat(errors).contains("A PENDING claim must not have a reviewer assigned");
    }

    @Test
    @DisplayName("PENDING with reviewedAt produces error")
    void testPendingWithReviewedAt() {
        ExpenseClaim claim = pendingClaim();
        claim.setReviewedAt(OffsetDateTime.now());

        List<String> errors = ExpenseClaimValidator.validate(claim);
        assertThat(errors).contains("A PENDING claim must not have a reviewed-at timestamp");
    }

    @Test
    @DisplayName("APPROVED without reviewer produces error")
    void testApprovedWithoutReviewer() {
        ExpenseClaim claim = pendingClaim();
        claim.setStatus(ClaimStatus.APPROVED);
        claim.setReviewedAt(OffsetDateTime.now());

        List<String> errors = ExpenseClaimValidator.validate(claim);
        assertThat(errors).contains("A APPROVED claim must have a reviewer assigned");
    }

    @Test
    @DisplayName("APPROVED without reviewedAt produces error")
    void testApprovedWithoutReviewedAt() {
        ExpenseClaim claim = pendingClaim();
        claim.setStatus(ClaimStatus.APPROVED);
        claim.setReviewedBy(admin());

        List<String> errors = ExpenseClaimValidator.validate(claim);
        assertThat(errors).contains("A APPROVED claim must have a reviewed-at timestamp");
    }

    @Test
    @DisplayName("Valid APPROVED claim - no errors")
    void testValidApproved() {
        ExpenseClaim claim = pendingClaim();
        claim.setStatus(ClaimStatus.APPROVED);
        claim.setReviewedBy(admin());
        claim.setReviewedAt(OffsetDateTime.now());

        List<String> errors = ExpenseClaimValidator.validate(claim);
        assertThat(errors).isEmpty();
    }

    @Test
    @DisplayName("Valid REJECTED claim - no errors")
    void testValidRejected() {
        ExpenseClaim claim = pendingClaim();
        claim.setStatus(ClaimStatus.REJECTED);
        claim.setReviewedBy(admin());
        claim.setReviewedAt(OffsetDateTime.now());

        List<String> errors = ExpenseClaimValidator.validate(claim);
        assertThat(errors).isEmpty();
    }

    @Test
    @DisplayName("Valid REQUEST_FOR_REOPENING claim - no errors")
    void testValidRequestForReopening() {
        ExpenseClaim claim = pendingClaim();
        claim.setStatus(ClaimStatus.REQUEST_FOR_REOPENING);
        claim.setReviewedBy(admin());
        claim.setReviewedAt(OffsetDateTime.now());

        List<String> errors = ExpenseClaimValidator.validate(claim);
        assertThat(errors).isEmpty();
    }

    @Test
    @DisplayName("Multiple errors - zero amount + APPROVED without reviewer/reviewedAt")
    void testMultipleErrors() {
        ExpenseClaim claim = pendingClaim();
        claim.setAmount(BigDecimal.ZERO);
        claim.setStatus(ClaimStatus.APPROVED);

        List<String> errors = ExpenseClaimValidator.validate(claim);
        assertThat(errors).hasSize(3);
    }
}
