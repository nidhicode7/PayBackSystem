package in.dicepay.reimbursement.validation;

import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.model.ExpenseClaim;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Business-rule validator for {@link ExpenseClaim} entities.
 *
 * <p>Mirrors the database-level CHECK constraints so that violations
 * are caught <em>before</em> hitting the database, producing clearer
 * error messages for API consumers.</p>
 *
 * <ul>
 *   <li>{@code amount > 0}</li>
 *   <li>PENDING → {@code reviewed_by} IS NULL AND {@code reviewed_at} IS NULL</li>
 *   <li>APPROVED / REJECTED / REQUEST_FOR_REOPENING → {@code reviewed_by} IS NOT NULL AND {@code reviewed_at} IS NOT NULL</li>
 * </ul>
 */
public final class ExpenseClaimValidator {

    private static final Logger log = LoggerFactory.getLogger(ExpenseClaimValidator.class);

    private ExpenseClaimValidator() {
        // Utility class — no instantiation
    }

    
    /**
     * Validates an expense claim entity against business rules.
     *
     * @param claim the claim to validate
     * @return list of validation error messages (empty if valid)
     */
    public static List<String> validate(ExpenseClaim claim) {
        log.debug("Validating ExpenseClaim — claimId: {}, status: {}", claim.getId(), claim.getStatus());
        List<String> errors = new ArrayList<>();

        // Amount must be positive
        if (claim.getAmount() == null || claim.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            errors.add("Amount must be greater than zero");
        }

        // Status-review consistency
        ClaimStatus status = claim.getStatus();
        UUID reviewedBy = claim.getReviewedBy() != null ? claim.getReviewedBy().getId() : null;
        OffsetDateTime reviewedAt = claim.getReviewedAt();

        if (status == ClaimStatus.PENDING) {
            if (reviewedBy != null) {
                errors.add("A PENDING claim must not have a reviewer assigned");
            }
            if (reviewedAt != null) {
                errors.add("A PENDING claim must not have a reviewed-at timestamp");
            }
        } else if (status == ClaimStatus.APPROVED || status == ClaimStatus.REJECTED
                || status == ClaimStatus.REQUEST_FOR_REOPENING) {
            if (reviewedBy == null) {
                errors.add("A " + status + " claim must have a reviewer assigned");
            }
            if (reviewedAt == null) {
                errors.add("A " + status + " claim must have a reviewed-at timestamp");
            }
        }

        if (!errors.isEmpty()) {
            log.warn("ExpenseClaim validation failed — claimId: {}, errors: {}", claim.getId(), errors);
        }

        return errors;
    }
}
