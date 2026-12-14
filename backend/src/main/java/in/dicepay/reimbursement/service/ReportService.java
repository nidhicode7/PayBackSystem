package in.dicepay.reimbursement.service;

import in.dicepay.reimbursement.dto.report.AnalyticsDTO;
import in.dicepay.reimbursement.dto.report.CategoryBreakdownDTO;
import in.dicepay.reimbursement.dto.report.ReportSummaryDTO;
import in.dicepay.reimbursement.dto.report.TopClaimantDTO;
import in.dicepay.reimbursement.dto.report.TrendDataPointDTO;

import java.io.OutputStream;
import java.time.LocalDate;
import java.util.List;
import in.dicepay.reimbursement.dto.ExpenseClaimSearchCriteria;

/**
 * Service contract for admin reports and analytics.
 */
public interface ReportService {

    /**
     * Returns high-level KPI summary for the reports dashboard.
     */
    ReportSummaryDTO getSummary();

    /**
     * Returns comprehensive operational analytics: SLA/aging,
     * approval-time distribution, reopen insights, month-over-month.
     */
    AnalyticsDTO getAnalytics();

    /**
     * Returns monthly trend data for the last {@code months} months.
     *
     * @param months number of months to include (default 12)
     * @return list of monthly data points, ordered chronologically
     */
    List<TrendDataPointDTO> getMonthlyTrends(int months);

    /**
     * Returns claim amounts and counts grouped by expense category.
     *
     * @param from optional start date filter
     * @param to   optional end date filter
     * @return list of category breakdowns
     */
    List<CategoryBreakdownDTO> getCategoryBreakdown(LocalDate from, LocalDate to);

    /**
     * Returns top claimants by total claimed amount.
     *
     * @param limit max results (default 10)
     * @param from  optional start date filter
     * @param to    optional end date filter
     * @return list of top claimants ordered by total amount descending
     */
    List<TopClaimantDTO> getTopClaimants(int limit, LocalDate from, LocalDate to);

    /**
     * Streams all claims matching filters as CSV to the given output stream.
     * Uses cursor-based streaming to avoid loading everything into memory.
     *
     * @param status optional status filter
     * @param from   optional start date
     * @param to     optional end date
     * @param out    output stream to write CSV data to
     */
    void streamClaimsCsv(String status, LocalDate from, LocalDate to, OutputStream out);

    /**
     * Generates the CSV report and emails it as an attachment.
     *
     * @param email  recipient email address
     * @param status optional status filter
     * @param from   optional start date
     * @param to     optional end date
     */
    void emailClaimsCsvReport(String email, String status, LocalDate from, LocalDate to);

    /**
     * Generates and emails the employee's expense claims as CSV.
     * Only includes claims belonging to the specified user.
     *
     * @param userId   the employee's user ID
     * @param email    recipient email address (optional, will use user's email if
     *                 null)
     * @param criteria search criteria for filtering claims
     */
    void emailEmployeeClaimsCsvReport(java.util.UUID userId, String email, ExpenseClaimSearchCriteria criteria);
}
