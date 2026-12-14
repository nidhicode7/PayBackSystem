package in.dicepay.reimbursement.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/**
 * Custom validation annotation that ensures a claim review status
 * is APPROVED or REJECTED (not PENDING or REQUEST_FOR_REOPENING).
 * An admin can only approve or reject a claim.
 * REQUEST_FOR_REOPENING is set by the employee via a separate endpoint.
 */
@Documented
@Constraint(validatedBy = ClaimReviewStatusValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidClaimReviewStatus {
    

    String message() default "Review status must be APPROVED or REJECTED";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
