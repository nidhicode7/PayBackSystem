package in.dicepay.reimbursement.dto.report;

import lombok.*;

import java.math.BigDecimal;

/**
 * Expense breakdown by category.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CategoryBreakdownDTO {

    private String category;
    private long claimCount;
    private BigDecimal totalAmount;
}
