package in.dicepay.reimbursement.dto;

import lombok.*;

import java.math.BigDecimal;

/**
 * DTO for the admin dashboard summary statistics.
 *
 * <p>Returns aggregate counts (total, pending, approved, rejected)
 * and the total claim amount across all claims.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DashboardStatsDTO {

    private long total;
    private long pending;
    private long approved;
    private long rejected;
    private long requestForReopening;
    private BigDecimal totalAmount;
}
