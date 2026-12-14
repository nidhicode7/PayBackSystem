package in.dicepay.reimbursement.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.enums.ExpenseCategory;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Lightweight DTO for paginated claim listings.
 *
 * <p>Contains only summary fields to keep list responses small and fast.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExpenseClaimSummaryDTO {

    private UUID id;

    private String title;

    private ExpenseCategory expenseType;

    private BigDecimal amount;

    private LocalDate expenseDate;

    private ClaimStatus status;

    private OffsetDateTime createdAt;

    private String summary;
}
