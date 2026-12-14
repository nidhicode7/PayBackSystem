package in.dicepay.reimbursement.dto.report;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

/**
 * Comprehensive analytics payload returned by {@code GET /admin/reports/analytics}.
 * <p>
 * Contains SLA/aging metrics, approval-time distribution buckets,
 * reopen insights, and month-over-month comparison — all computed
 * server-side for accuracy and performance.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnalyticsDTO {

    // ── SLA / Aging ─────────────────────────────────────────────────
    private long pendingOver3Days;
    private long pendingOver7Days;
    private long pendingOver5Days;
    private long oldestPendingDays;

    // ── Approval-Time Distribution ──────────────────────────────────
    private List<ApprovalTimeBucket> approvalTimeDistribution;

    // ── Reopen Insights ─────────────────────────────────────────────
    private double reopenRatePercent;
    private long reopenOpenOver5Days;
    private String mostReopenedCategory;
    private long mostReopenedCategoryCount;
    private String topReopenEmployee;
    private long topReopenEmployeeCount;

    // ── Month-over-Month Comparison ─────────────────────────────────
    private MonthComparison monthComparison;

    // ── Inner types ─────────────────────────────────────────────────

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ApprovalTimeBucket {
        private String label;
        private long count;
        private double percent;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MonthComparison {
        private long currentCount;
        private BigDecimal currentAmount;
        private Double countDeltaPercent;   // null when no baseline
        private Double amountDeltaPercent;  // null when no baseline
    }
}
