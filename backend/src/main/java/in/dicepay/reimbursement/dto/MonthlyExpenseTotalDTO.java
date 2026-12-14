package in.dicepay.reimbursement.dto;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * DTO for monthly aggregated expense totals.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MonthlyExpenseTotalDTO {

    /**
     * Month in {@code yyyy-MM} format.
     */
    private String month;

    private BigDecimal totalAmount;
}
