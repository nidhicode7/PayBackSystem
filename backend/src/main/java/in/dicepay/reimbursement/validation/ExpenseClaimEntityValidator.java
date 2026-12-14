package in.dicepay.reimbursement.validation;

import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.model.ExpenseClaim;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;

/**
 * Validates an {@link ExpenseClaim} entity against the business rules
 * that mirror the database CHECK constraints.
 *
 * <p>This validator is triggered automatically by JPA/Hibernate on
 * pre-persist and pre-update when the entity is annotated with
 * {@link ValidExpenseClaim}.</p>
 *
 * <h3>Rules enforced</h3>
 * <ul>
 *   <li>{@code amount > 0}</li>
 *   <li>PENDING → {@code reviewedBy} IS NULL AND {@code reviewedAt} IS NULL</li>
 *   <li>APPROVED / REJECTED / REQUEST_FOR_REOPENING → {@code reviewedBy} IS NOT NULL AND {@code reviewedAt} IS NOT NULL</li>
 * </ul>
 */
public class ExpenseClaimEntityValidator
        implements ConstraintValidator<ValidExpenseClaim, ExpenseClaim> {

    private static final Logger log = LoggerFactory.getLogger(ExpenseClaimEntityValidator.class);

    @Override
    public void initialize(ValidExpenseClaim constraintAnnotation) {
        // No initialization required
    }

    @Override
    public boolean isValid(ExpenseClaim claim, ConstraintValidatorContext context) {
        if (claim == null) {
            return true; // @NotNull handles null checks separately
        }

        log.debug("Validating ExpenseClaim entity — claimId: {}, status: {}", claim.getId(), claim.getStatus());
        boolean valid = true;

        // Disable the default message so we can add field-specific violations
        context.disableDefaultConstraintViolation();

        // 1. Amount must be positive
        if (claim.getAmount() == null || claim.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            context.buildConstraintViolationWithTemplate("Amount must be greater than zero")
                    .addPropertyNode("amount")
                    .addConstraintViolation();
            valid = false;
        }

        // 2. Status-review consistency
        ClaimStatus status = claim.getStatus();
        boolean hasReviewer = claim.getReviewedBy() != null;
        boolean hasReviewedAt = claim.getReviewedAt() != null;

        if (status == ClaimStatus.PENDING) {
            if (hasReviewer) {
                context.buildConstraintViolationWithTemplate(
                                "A PENDING claim must not have a reviewer assigned")
                        .addPropertyNode("reviewedBy")
                        .addConstraintViolation();
                valid = false;
            }
            if (hasReviewedAt) {
                context.buildConstraintViolationWithTemplate(
                                "A PENDING claim must not have a reviewed-at timestamp")
                        .addPropertyNode("reviewedAt")
                        .addConstraintViolation();
                valid = false;
            }
        } else if (status == ClaimStatus.APPROVED || status == ClaimStatus.REJECTED
                || status == ClaimStatus.REQUEST_FOR_REOPENING) {
            if (!hasReviewer) {
                context.buildConstraintViolationWithTemplate(
                                "A " + status + " claim must have a reviewer assigned")
                        .addPropertyNode("reviewedBy")
                        .addConstraintViolation();
                valid = false;
            }
            if (!hasReviewedAt) {
                context.buildConstraintViolationWithTemplate(
                                "A " + status + " claim must have a reviewed-at timestamp")
                        .addPropertyNode("reviewedAt")
                        .addConstraintViolation();
                valid = false;
            }
        }

        if (!valid) {
            log.warn("ExpenseClaim entity validation failed — claimId: {}, status: {}", claim.getId(), status);
        }

        return valid;
    }
}
