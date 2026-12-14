package in.dicepay.reimbursement.model;

import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.enums.ExpenseCategory;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Projection model for summary-only claim data from repository layer.
 * This is NOT a DTO - it's a model used between repository and service layers.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseClaimSummary {

    private UUID id;
    private String title;
    private ExpenseCategory expenseType;
    private BigDecimal amount;
    private LocalDate expenseDate;
    private ClaimStatus status;
    private OffsetDateTime createdAt;
    private String summary;
}
