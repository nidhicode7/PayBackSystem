package in.dicepay.reimbursement.dto.report;

import lombok.*;

import java.math.BigDecimal;

/**
 * High-level KPI summary for the admin reports dashboard.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReportSummaryDTO {

    private long totalClaims;
    private long pendingClaims;
    private long approvedClaims;
    private long rejectedClaims;
    private long reopenRequestedClaims;

    private BigDecimal totalAmount;
    private BigDecimal pendingAmount;
    private BigDecimal approvedAmount;
    private BigDecimal rejectedAmount;

    /** Average time (in hours) from submission to first review for reviewed claims. */
    private double avgApprovalTimeHours;

    /** Approval rate as a percentage (0–100). */
    private double approvalRate;

    /** Rejection rate as a percentage (0–100). */
    private double rejectionRate;
}
