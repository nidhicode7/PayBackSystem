package in.dicepay.reimbursement.validation;

import in.dicepay.reimbursement.enums.ClaimStatus;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Validator implementation for {@link ValidClaimReviewStatus}.
 * Ensures that an admin review sets the status to APPROVED or REJECTED.
 * REQUEST_FOR_REOPENING is set by the employee, not the admin.
 */
public class ClaimReviewStatusValidator implements ConstraintValidator<ValidClaimReviewStatus, ClaimStatus> {

    private static final Logger log = LoggerFactory.getLogger(ClaimReviewStatusValidator.class);

    @Override
    public void initialize(ValidClaimReviewStatus constraintAnnotation) {
        // No initialization required
    }

    
    @Override
    public boolean isValid(ClaimStatus status, ConstraintValidatorContext context) {
        if (status == null) {
            // @NotNull handles null checks separately
            return true;
        }
        boolean valid = status == ClaimStatus.APPROVED
                || status == ClaimStatus.REJECTED;
        if (!valid) {
            log.warn("Invalid claim review status: {} — only APPROVED or REJECTED are allowed", status);
        }
        return valid;
    }
}
