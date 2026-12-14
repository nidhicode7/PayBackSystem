package in.dicepay.reimbursement.dto.report;

import lombok.*;

import java.math.BigDecimal;

/**
 * A single data point in a time-series trend (one per month).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TrendDataPointDTO {

    /** e.g. "2026-01" */
    private String period;

    private long claimCount;
    private BigDecimal totalAmount;
    private long approvedCount;
    private long rejectedCount;
}
