package in.dicepay.reimbursement.dto;

import lombok.*;

import java.util.List;

/**
 * DTO for the weekly claims sparkline chart on the admin dashboard.
 *
 * <p>Returns claim counts bucketed by day of the week (Mon–Sun)
 * for a configurable week offset (0 = current week, 1 = last week, etc.).</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WeeklyClaimStatsDTO {

    private List<DayCount> data;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DayCount {
        private String day;
        private long claims;
    }
}
