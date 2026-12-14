package in.dicepay.reimbursement.dto;

import java.math.BigDecimal;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Dashboard summary for an employee's expense claims.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExpenseDashboardSummaryDTO {

    private BigDecimal totalAmount;
    private BigDecimal pendingAmount;
    private BigDecimal approvedAmount;
    private BigDecimal rejectedAmount;
    private BigDecimal requestForReopeningAmount;

    private long totalCount;
    private long pendingCount;
    private long approvedCount;
    private long rejectedCount;
    private long requestForReopeningCount;

    private List<MonthlyExpenseTotalDTO> monthlyTotals;
}
