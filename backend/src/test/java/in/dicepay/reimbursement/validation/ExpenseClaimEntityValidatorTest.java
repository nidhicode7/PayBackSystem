package in.dicepay.reimbursement.validation;

import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.enums.ExpenseCategory;
import in.dicepay.reimbursement.enums.UserRole;
import in.dicepay.reimbursement.model.ExpenseClaim;
import in.dicepay.reimbursement.model.User;
import jakarta.validation.ConstraintValidatorContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ExpenseClaimEntityValidator Tests")
class ExpenseClaimEntityValidatorTest {

    private ExpenseClaimEntityValidator validator;

    @Mock private ConstraintValidatorContext context;
    @Mock private ConstraintValidatorContext.ConstraintViolationBuilder violationBuilder;
    @Mock private ConstraintValidatorContext.ConstraintViolationBuilder.NodeBuilderCustomizableContext nodeBuilder;

    @BeforeEach
    void setUp() {
        validator = new ExpenseClaimEntityValidator();
        validator.initialize(null);

        lenient().doNothing().when(context).disableDefaultConstraintViolation();
        lenient().when(context.buildConstraintViolationWithTemplate(anyString()))
                .thenReturn(violationBuilder);
        lenient().when(violationBuilder.addPropertyNode(anyString()))
                .thenReturn(nodeBuilder);
        lenient().when(nodeBuilder.addConstraintViolation()).thenReturn(context);
    }

    private ExpenseClaim validPendingClaim() {
        User employee = User.builder().id(UUID.randomUUID()).name("Test").email("test@test.com")
                .role(UserRole.EMPLOYEE).build();
        ExpenseClaim claim = new ExpenseClaim();
        claim.setId(UUID.randomUUID());
        claim.setUser(employee);
        claim.setTitle("Test Claim");
        claim.setExpenseType(ExpenseCategory.TRAVEL);
        claim.setAmount(new BigDecimal("100.00"));
        claim.setDescription("Test");
        claim.setExpenseDate(LocalDate.now());
        claim.setStatus(ClaimStatus.PENDING);
        return claim;
    }

    @Test
    @DisplayName("Null claim is valid")
    void testNullClaim_IsValid() {
        assertThat(validator.isValid(null, context)).isTrue();
    }

    /**
     * Test a valid PENDING claim with no reviewer and no reviewedAt timestamp, expecting it to be valid.
     */
    @Test
    @DisplayName("Valid PENDING claim - no reviewer, no reviewedAt")
    void testValidPendingClaim() {
        assertThat(validator.isValid(validPendingClaim(), context)).isTrue();
    }

    /**
     * Test a claim with null amount, expecting it to be invalid and a violation message about amount being greater than zero.
     */
    @Test
    @DisplayName("Null amount is invalid")
    void testNullAmount() {
        ExpenseClaim claim = validPendingClaim();
        claim.setAmount(null);

        assertThat(validator.isValid(claim, context)).isFalse();
        verify(context).buildConstraintViolationWithTemplate("Amount must be greater than zero");
    }

    /**
     * Test a claim with zero amount, expecting it to be invalid and a violation message about amount being greater than zero.
     */
    @Test
    @DisplayName("Zero amount is invalid")
    void testZeroAmount() {
        ExpenseClaim claim = validPendingClaim();
        claim.setAmount(BigDecimal.ZERO);

        assertThat(validator.isValid(claim, context)).isFalse();
    }

    /**
     * Test a claim with negative amount, expecting it to be invalid and a violation message about amount being greater than zero.
     */
    @Test
    @DisplayName("Negative amount is invalid")
    void testNegativeAmount() {
        ExpenseClaim claim = validPendingClaim();
        claim.setAmount(new BigDecimal("-10.00"));

        assertThat(validator.isValid(claim, context)).isFalse();
    }

    @Test
    @DisplayName("PENDING with reviewer is invalid")
    void testPendingWithReviewer() {
        User reviewer = User.builder().id(UUID.randomUUID()).role(UserRole.ADMIN).build();
        ExpenseClaim claim = validPendingClaim();
        claim.setReviewedBy(reviewer);

        assertThat(validator.isValid(claim, context)).isFalse();
        verify(context).buildConstraintViolationWithTemplate(
                "A PENDING claim must not have a reviewer assigned");
    }

    @Test
    @DisplayName("PENDING with reviewedAt is invalid")
    void testPendingWithReviewedAt() {
        ExpenseClaim claim = validPendingClaim();
        claim.setReviewedAt(OffsetDateTime.now());

        assertThat(validator.isValid(claim, context)).isFalse();
        verify(context).buildConstraintViolationWithTemplate(
                "A PENDING claim must not have a reviewed-at timestamp");
    }

    @Test
    @DisplayName("APPROVED without reviewer is invalid")
    void testApprovedWithoutReviewer() {
        ExpenseClaim claim = validPendingClaim();
        claim.setStatus(ClaimStatus.APPROVED);
        claim.setReviewedAt(OffsetDateTime.now());

        assertThat(validator.isValid(claim, context)).isFalse();
        verify(context).buildConstraintViolationWithTemplate(
                "A APPROVED claim must have a reviewer assigned");
    }

    @Test
    @DisplayName("APPROVED without reviewedAt is invalid")
    void testApprovedWithoutReviewedAt() {
        User reviewer = User.builder().id(UUID.randomUUID()).role(UserRole.ADMIN).build();
        ExpenseClaim claim = validPendingClaim();
        claim.setStatus(ClaimStatus.APPROVED);
        claim.setReviewedBy(reviewer);

        assertThat(validator.isValid(claim, context)).isFalse();
        verify(context).buildConstraintViolationWithTemplate(
                "A APPROVED claim must have a reviewed-at timestamp");
    }

    @Test
    @DisplayName("Valid APPROVED claim - has reviewer and reviewedAt")
    void testValidApprovedClaim() {
        User reviewer = User.builder().id(UUID.randomUUID()).role(UserRole.ADMIN).build();
        ExpenseClaim claim = validPendingClaim();
        claim.setStatus(ClaimStatus.APPROVED);
        claim.setReviewedBy(reviewer);
        claim.setReviewedAt(OffsetDateTime.now());

        assertThat(validator.isValid(claim, context)).isTrue();
    }

    @Test
    @DisplayName("Valid REJECTED claim")
    void testValidRejectedClaim() {
        User reviewer = User.builder().id(UUID.randomUUID()).role(UserRole.ADMIN).build();
        ExpenseClaim claim = validPendingClaim();
        claim.setStatus(ClaimStatus.REJECTED);
        claim.setReviewedBy(reviewer);
        claim.setReviewedAt(OffsetDateTime.now());

        assertThat(validator.isValid(claim, context)).isTrue();
    }

    @Test
    @DisplayName("Valid REQUEST_FOR_REOPENING claim")
    void testValidRequestForReopeningClaim() {
        User reviewer = User.builder().id(UUID.randomUUID()).role(UserRole.ADMIN).build();
        ExpenseClaim claim = validPendingClaim();
        claim.setStatus(ClaimStatus.REQUEST_FOR_REOPENING);
        claim.setReviewedBy(reviewer);
        claim.setReviewedAt(OffsetDateTime.now());

        assertThat(validator.isValid(claim, context)).isTrue();
    }

    @Test
    @DisplayName("REJECTED without reviewer and reviewedAt - two violations")
    void testRejectedWithoutBoth() {
        ExpenseClaim claim = validPendingClaim();
        claim.setStatus(ClaimStatus.REJECTED);

        assertThat(validator.isValid(claim, context)).isFalse();
        verify(context, times(2)).buildConstraintViolationWithTemplate(anyString());
    }

    @Test
    @DisplayName("Multiple violations - zero amount + PENDING with reviewer")
    void testMultipleViolations() {
        User reviewer = User.builder().id(UUID.randomUUID()).role(UserRole.ADMIN).build();
        ExpenseClaim claim = validPendingClaim();
        claim.setAmount(BigDecimal.ZERO);
        claim.setReviewedBy(reviewer);
        claim.setReviewedAt(OffsetDateTime.now());

        assertThat(validator.isValid(claim, context)).isFalse();
        // amount + reviewedBy + reviewedAt = 3 violations
        verify(context, times(3)).buildConstraintViolationWithTemplate(anyString());
    }
}
