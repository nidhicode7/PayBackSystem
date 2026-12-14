package in.dicepay.reimbursement.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.validation.ValidClaimReviewStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

/**
 * DTO for an admin reviewing (approving/rejecting) an expense claim.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExpenseClaimReviewDTO {

    @NotNull(message = "Status is required")
    @ValidClaimReviewStatus
    private ClaimStatus status;

    @Size(max = 500, message = "Admin comment must not exceed 500 characters")
    private String adminComment;
}
