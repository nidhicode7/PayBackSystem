package in.dicepay.reimbursement.dto;

import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.enums.ExpenseCategory;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Encapsulates query parameters for claim search.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExpenseClaimSearchCriteria {

    private String search;

    private ClaimStatus status;

    private ExpenseCategory expenseType;

    private BigDecimal minAmount;

    private BigDecimal maxAmount;

    private LocalDate startDate;

    private LocalDate endDate;
}
