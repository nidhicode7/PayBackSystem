package in.dicepay.reimbursement.service;

import in.dicepay.reimbursement.dto.ExpenseClaimSearchCriteria;
import in.dicepay.reimbursement.dto.report.AnalyticsDTO;
import in.dicepay.reimbursement.dto.report.CategoryBreakdownDTO;
import in.dicepay.reimbursement.dto.report.ReportSummaryDTO;
import in.dicepay.reimbursement.dto.report.TopClaimantDTO;
import in.dicepay.reimbursement.dto.report.TrendDataPointDTO;
import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.model.ExpenseClaim;
import in.dicepay.reimbursement.repository.ExpenseClaimRepository;
import in.dicepay.reimbursement.repository.UserRepository;
import in.dicepay.reimbursement.repository.spec.ExpenseClaimSpecifications;
import in.dicepay.reimbursement.util.EmailService;
import in.dicepay.reimbursement.model.User;
import in.dicepay.reimbursement.common.ResourceNotFoundException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Implementation of {@link ReportService} using JPA/JPQL aggregate queries.
 * All reads are {@code readOnly} transactions for performance.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private final ExpenseClaimRepository claimRepository;
    private final EntityManager entityManager;
    private final EmailService emailService;
    private final UserRepository userRepository;

    // ── Summary KPIs ────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "reportSummary", key = "'global'")
    public ReportSummaryDTO getSummary() {
        log.info("Generating report summary KPIs");

        List<Object[]> rows = claimRepository.getDashboardAggregates();
        Object[] row = (rows == null || rows.isEmpty() || rows.get(0) == null)
                ? new Object[]{0L, 0L, 0L, 0L, 0L, BigDecimal.ZERO}
                : rows.get(0);

        long total = toLong(row[0]);
        long pending = toLong(row[1]);
        long approved = toLong(row[2]);
        long rejected = toLong(row[3]);
        long reopenRequested = toLong(row[4]);
        BigDecimal totalAmount = toBigDecimal(row[5]);

        // Per-status amounts
        BigDecimal pendingAmount = sumAmountByStatus(ClaimStatus.PENDING);
        BigDecimal approvedAmount = sumAmountByStatus(ClaimStatus.APPROVED);
        BigDecimal rejectedAmount = sumAmountByStatus(ClaimStatus.REJECTED);

        // Avg approval time
        double avgHours = getAvgApprovalTimeHours();

        // Rates
        long reviewed = approved + rejected;
        double approvalRate = reviewed > 0 ? (approved * 100.0) / reviewed : 0.0;
        double rejectionRate = reviewed > 0 ? (rejected * 100.0) / reviewed : 0.0;

        log.info("Report summary generated — total: {}, pending: {}, approved: {}, rejected: {}",
                total, pending, approved, rejected);

        return ReportSummaryDTO.builder()
                .totalClaims(total)
                .pendingClaims(pending)
                .approvedClaims(approved)
                .rejectedClaims(rejected)
                .reopenRequestedClaims(reopenRequested)
                .totalAmount(totalAmount)
                .pendingAmount(pendingAmount)
                .approvedAmount(approvedAmount)
                .rejectedAmount(rejectedAmount)
                .avgApprovalTimeHours(Math.round(avgHours * 100.0) / 100.0)
                .approvalRate(Math.round(approvalRate * 100.0) / 100.0)
                .rejectionRate(Math.round(rejectionRate * 100.0) / 100.0)
                .build();
    }

    // ── Monthly Trends ──────────────────────────────────────────────────

    // ── Comprehensive Analytics ──────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "reportAnalytics", key = "'global'")
    public AnalyticsDTO getAnalytics() {
        log.info("Generating comprehensive analytics");

        // 1. SLA / Aging — counts of PENDING/REQUEST_FOR_REOPENING claims by age
        long pendingOverThreeDays = 0, pendingOverFiveDays = 0, pendingOverSevenDays = 0, oldestPendingDays = 0;
        try {
            @SuppressWarnings("unchecked")
            List<Object[]> agingRows = entityManager.createNativeQuery(
                    "SELECT " +
                            "  COUNT(*) FILTER (WHERE EXTRACT(EPOCH FROM (NOW() - created_at)) / 86400 > 3), " +
                            "  COUNT(*) FILTER (WHERE EXTRACT(EPOCH FROM (NOW() - created_at)) / 86400 > 5), " +
                            "  COUNT(*) FILTER (WHERE EXTRACT(EPOCH FROM (NOW() - created_at)) / 86400 > 7), " +
                            "  COALESCE(MAX(EXTRACT(EPOCH FROM (NOW() - created_at)) / 86400), 0) " +
                            "FROM expense_claims " +
                            "WHERE status IN ('PENDING', 'REQUEST_FOR_REOPENING')"
            ).getResultList();
            if (!agingRows.isEmpty() && agingRows.get(0) != null) {
                Object[] agingRow = agingRows.get(0);
                pendingOverThreeDays = toLong(agingRow[0]);
                pendingOverFiveDays = toLong(agingRow[1]);
                pendingOverSevenDays = toLong(agingRow[2]);
                oldestPendingDays = (long) Math.floor(toDouble(agingRow[3]));
            }
        } catch (Exception e) {
            log.warn("Failed to compute aging metrics", e);
        }

        // 2. Approval-Time Distribution — using (reviewed_at - created_at)
        List<AnalyticsDTO.ApprovalTimeBucket> buckets = computeApprovalTimeBuckets();

        // 3. Reopen Insights
        double reopenRate = 0;
        long reopenOpenOverFiveDays = 0;
        String topReopenCategory = "—";
        long topReopenCategoryCount = 0;
        String topReopenEmployee = "—";
        long topReopenEmployeeCount = 0;

        try {
            // reopen rate
            Object totalObj = entityManager.createQuery(
                    "SELECT COUNT(c) FROM ExpenseClaim c").getSingleResult();
            long total = toLong(totalObj);

            Object reopenObj = entityManager.createQuery(
                    "SELECT COUNT(c) FROM ExpenseClaim c WHERE c.status = :status")
                    .setParameter("status", ClaimStatus.REQUEST_FOR_REOPENING)
                    .getSingleResult();
            long reopenCount = toLong(reopenObj);
            reopenRate = total > 0 ? (reopenCount * 100.0) / total : 0;

            // reopen > 5 days
            Object reopenOverFiveResult = entityManager.createNativeQuery(
                    "SELECT COUNT(*) FROM expense_claims " +
                            "WHERE status = 'REQUEST_FOR_REOPENING' " +
                            "AND EXTRACT(EPOCH FROM (NOW() - created_at)) / 86400 > 5"
            ).getSingleResult();
            reopenOpenOverFiveDays = toLong(reopenOverFiveResult);

            // Most reopened category
            @SuppressWarnings("unchecked")
            List<Object[]> catRows = entityManager.createQuery(
                    "SELECT CAST(c.expenseType AS java.lang.String), COUNT(c) " +
                            "FROM ExpenseClaim c WHERE c.status = :status " +
                            "GROUP BY c.expenseType ORDER BY COUNT(c) DESC")
                    .setParameter("status", ClaimStatus.REQUEST_FOR_REOPENING)
                    .setMaxResults(1)
                    .getResultList();
            if (!catRows.isEmpty()) {
                topReopenCategory = String.valueOf(catRows.get(0)[0]);
                topReopenCategoryCount = toLong(catRows.get(0)[1]);
            }

            // Top reopen employee
            @SuppressWarnings("unchecked")
            List<Object[]> empRows = entityManager.createQuery(
                    "SELECT c.user.name, COUNT(c) " +
                            "FROM ExpenseClaim c WHERE c.status = :status " +
                            "GROUP BY c.user.name ORDER BY COUNT(c) DESC")
                    .setParameter("status", ClaimStatus.REQUEST_FOR_REOPENING)
                    .setMaxResults(1)
                    .getResultList();
            if (!empRows.isEmpty()) {
                topReopenEmployee = String.valueOf(empRows.get(0)[0]);
                topReopenEmployeeCount = toLong(empRows.get(0)[1]);
            }
        } catch (Exception e) {
            log.warn("Failed to compute reopen insights", e);
        }

        // 4. Month-over-month comparison from trends
        List<TrendDataPointDTO> recentTrends = getMonthlyTrends(2);
        AnalyticsDTO.MonthComparison monthComp = null;
        if (recentTrends.size() >= 2) {
            TrendDataPointDTO current = recentTrends.get(recentTrends.size() - 1);
            TrendDataPointDTO previous = recentTrends.get(recentTrends.size() - 2);
            monthComp = AnalyticsDTO.MonthComparison.builder()
                    .currentCount(current.getClaimCount())
                    .currentAmount(current.getTotalAmount())
                    .countDeltaPercent(pctChange(current.getClaimCount(), previous.getClaimCount()))
                    .amountDeltaPercent(pctChange(
                            current.getTotalAmount().doubleValue(),
                            previous.getTotalAmount().doubleValue()))
                    .build();
        } else if (recentTrends.size() == 1) {
            TrendDataPointDTO current = recentTrends.get(0);
            monthComp = AnalyticsDTO.MonthComparison.builder()
                    .currentCount(current.getClaimCount())
                    .currentAmount(current.getTotalAmount())
                    .countDeltaPercent(null)
                    .amountDeltaPercent(null)
                    .build();
        }

        log.info("Analytics generated — pendingOver3d: {}, reopenRate: {}%", pendingOverThreeDays, Math.round(reopenRate * 100.0) / 100.0);

        return AnalyticsDTO.builder()
                .pendingOver3Days(pendingOverThreeDays)
                .pendingOver5Days(pendingOverFiveDays)
                .pendingOver7Days(pendingOverSevenDays)
                .oldestPendingDays(oldestPendingDays)
                .approvalTimeDistribution(buckets)
                .reopenRatePercent(Math.round(reopenRate * 100.0) / 100.0)
                .reopenOpenOver5Days(reopenOpenOverFiveDays)
                .mostReopenedCategory(topReopenCategory)
                .mostReopenedCategoryCount(topReopenCategoryCount)
                .topReopenEmployee(topReopenEmployee)
                .topReopenEmployeeCount(topReopenEmployeeCount)
                .monthComparison(monthComp)
                .build();
    }

    /**
     * Computes approval-time distribution buckets using native SQL.
     * Uses (reviewed_at - created_at) for reviewed claims.
     */
    private List<AnalyticsDTO.ApprovalTimeBucket> computeApprovalTimeBuckets() {
        long lt24h = 0, d1to3 = 0, d3to7 = 0, gt7d = 0;
        try {
            @SuppressWarnings("unchecked")
            List<Object[]> rows = entityManager.createNativeQuery(
                    "SELECT " +
                            "  COUNT(*) FILTER (WHERE hours < 24), " +
                            "  COUNT(*) FILTER (WHERE hours >= 24 AND hours < 72), " +
                            "  COUNT(*) FILTER (WHERE hours >= 72 AND hours < 168), " +
                            "  COUNT(*) FILTER (WHERE hours >= 168) " +
                            "FROM (" +
                            "  SELECT EXTRACT(EPOCH FROM (reviewed_at - created_at)) / 3600.0 AS hours " +
                            "  FROM expense_claims " +
                            "  WHERE status IN ('APPROVED', 'REJECTED') AND reviewed_at IS NOT NULL" +
                            ") sub"
            ).getResultList();
            if (!rows.isEmpty() && rows.get(0) != null) {
                Object[] bucketRow = rows.get(0);
                lt24h = toLong(bucketRow[0]);
                d1to3 = toLong(bucketRow[1]);
                d3to7 = toLong(bucketRow[2]);
                gt7d  = toLong(bucketRow[3]);
            }
        } catch (Exception e) {
            log.warn("Failed to compute approval time distribution", e);
        }

        long total = lt24h + d1to3 + d3to7 + gt7d;
        return List.of(
                AnalyticsDTO.ApprovalTimeBucket.builder()
                        .label("< 24h").count(lt24h)
                        .percent(total > 0 ? (lt24h * 100.0) / total : 0).build(),
                AnalyticsDTO.ApprovalTimeBucket.builder()
                        .label("1-3 days").count(d1to3)
                        .percent(total > 0 ? (d1to3 * 100.0) / total : 0).build(),
                AnalyticsDTO.ApprovalTimeBucket.builder()
                        .label("3-7 days").count(d3to7)
                        .percent(total > 0 ? (d3to7 * 100.0) / total : 0).build(),
                AnalyticsDTO.ApprovalTimeBucket.builder()
                        .label("> 7 days").count(gt7d)
                        .percent(total > 0 ? (gt7d * 100.0) / total : 0).build()
        );
    }

    private static Double pctChange(double current, double previous) {
        if (previous == 0) return null;
        return Math.round(((current - previous) / previous) * 10000.0) / 100.0;
    }

    private static double toDouble(Object obj) {
        return obj instanceof Number n ? n.doubleValue() : 0.0;
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "reportTrends", key = "#months")
    public List<TrendDataPointDTO> getMonthlyTrends(int months) {
        log.info("Generating monthly trends — months: {}", months);

        int clampedMonths = Math.min(Math.max(months, 1), 24);
        OffsetDateTime since = OffsetDateTime.now().minusMonths(clampedMonths).withDayOfMonth(1)
                .withHour(0).withMinute(0).withSecond(0).withNano(0);

        @SuppressWarnings("unchecked")
        List<Object[]> rows = entityManager.createQuery(
                        "SELECT YEAR(c.createdAt), MONTH(c.createdAt), COUNT(c), COALESCE(SUM(c.amount), 0), " +
                                "SUM(CASE WHEN c.status = 'APPROVED' THEN 1 ELSE 0 END), " +
                                "SUM(CASE WHEN c.status = 'REJECTED' THEN 1 ELSE 0 END) " +
                                "FROM ExpenseClaim c WHERE c.createdAt >= :since " +
                                "GROUP BY YEAR(c.createdAt), MONTH(c.createdAt) " +
                                "ORDER BY YEAR(c.createdAt), MONTH(c.createdAt)")
                .setParameter("since", since)
                .getResultList();

        List<TrendDataPointDTO> result = new ArrayList<>();
        for (Object[] row : rows) {
            int year = row[0] != null ? ((Number) row[0]).intValue() : 0;
            int month = row[1] != null ? ((Number) row[1]).intValue() : 0;
            result.add(TrendDataPointDTO.builder()
                    .period(String.format("%04d-%02d", year, month))
                    .claimCount(toLong(row[2]))
                    .totalAmount(toBigDecimal(row[3]))
                    .approvedCount(toLong(row[4]))
                    .rejectedCount(toLong(row[5]))
                    .build());
        }
        log.info("Monthly trends generated — {} data points", result.size());
        return result;
    }

    // ── Category Breakdown ──────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "reportCategoryBreakdown", key = "(#from != null ? #from.toString() : 'all') + '_' + (#to != null ? #to.toString() : 'all')")
    public List<CategoryBreakdownDTO> getCategoryBreakdown(LocalDate from, LocalDate to) {
        log.info("Generating category breakdown — from: {}, to: {}", from, to);

        StringBuilder jpql = new StringBuilder(
                "SELECT CAST(c.expenseType AS java.lang.String), COUNT(c), COALESCE(SUM(c.amount), 0) " +
                        "FROM ExpenseClaim c WHERE 1=1 ");
        if (from != null) jpql.append("AND c.expenseDate >= :from ");
        if (to != null) jpql.append("AND c.expenseDate <= :to ");
        jpql.append("GROUP BY c.expenseType ORDER BY SUM(c.amount) DESC");

        var query = entityManager.createQuery(jpql.toString());
        if (from != null) query.setParameter("from", from);
        if (to != null) query.setParameter("to", to);

        @SuppressWarnings("unchecked")
        List<Object[]> rows = query.getResultList();

        List<CategoryBreakdownDTO> result = new ArrayList<>();
        for (Object[] row : rows) {
            result.add(CategoryBreakdownDTO.builder()
                    .category(String.valueOf(row[0]))
                    .claimCount(toLong(row[1]))
                    .totalAmount(toBigDecimal(row[2]))
                    .build());
        }
        log.info("Category breakdown generated — {} categories", result.size());
        return result;
    }

    // ── Top Claimants ───────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "reportTopClaimants", key = "#limit + '_' + (#from != null ? #from.toString() : 'all') + '_' + (#to != null ? #to.toString() : 'all')")
    public List<TopClaimantDTO> getTopClaimants(int limit, LocalDate from, LocalDate to) {
        log.info("Generating top claimants — limit: {}, from: {}, to: {}", limit, from, to);

        int clampedLimit = Math.min(Math.max(limit, 1), 50);

        StringBuilder jpql = new StringBuilder(
                "SELECT c.user.id, c.user.name, c.user.email, COUNT(c), COALESCE(SUM(c.amount), 0) " +
                        "FROM ExpenseClaim c WHERE 1=1 ");
        if (from != null) jpql.append("AND c.expenseDate >= :from ");
        if (to != null) jpql.append("AND c.expenseDate <= :to ");
        jpql.append("GROUP BY c.user.id, c.user.name, c.user.email ORDER BY SUM(c.amount) DESC");

        var query = entityManager.createQuery(jpql.toString());
        if (from != null) query.setParameter("from", from);
        if (to != null) query.setParameter("to", to);
        query.setMaxResults(clampedLimit);

        @SuppressWarnings("unchecked")
        List<Object[]> rows = query.getResultList();

        List<TopClaimantDTO> result = new ArrayList<>();
        for (Object[] row : rows) {
            result.add(TopClaimantDTO.builder()
                    .userId(row[0] != null ? (UUID) row[0] : null)
                    .name(row[1] != null ? (String) row[1] : "Unknown")
                    .email(row[2] != null ? (String) row[2] : "")
                    .claimCount(toLong(row[3]))
                    .totalAmount(toBigDecimal(row[4]))
                    .build());
        }
        log.info("Top claimants generated — {} results", result.size());
        return result;
    }

    // ── CSV Export (streaming) ──────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public void streamClaimsCsv(String status, LocalDate from, LocalDate to, OutputStream out) {
        log.info("Streaming CSV export — status: {}, from: {}, to: {}", status, from, to);

        ClaimStatus parsedStatus = parseStatus(status);

        StringBuilder jpql = new StringBuilder(
                "SELECT c FROM ExpenseClaim c LEFT JOIN FETCH c.user LEFT JOIN FETCH c.reviewedBy WHERE 1=1 ");
        if (parsedStatus != null) {
            jpql.append("AND c.status = :status ");
        }
        if (from != null) jpql.append("AND c.expenseDate >= :from ");
        if (to != null) jpql.append("AND c.expenseDate <= :to ");
        jpql.append("ORDER BY c.createdAt DESC");

        TypedQuery<ExpenseClaim> query = entityManager.createQuery(jpql.toString(), ExpenseClaim.class);
        if (parsedStatus != null) {
            query.setParameter("status", parsedStatus);
        }
        if (from != null) query.setParameter("from", from);
        if (to != null) query.setParameter("to", to);

        List<ExpenseClaim> claims = query.getResultList();

        PrintWriter writer = new PrintWriter(new OutputStreamWriter(out, StandardCharsets.UTF_8));

        // Header
        writer.println("Claim ID,Employee Name,Employee Email,Title,Category,Amount,Expense Date,Status,Submitted At,Reviewed By,Reviewed At,Admin Comment");

        DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        DateTimeFormatter dateTimeFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        for (ExpenseClaim c : claims) {
            writer.print(csvEscape(c.getId().toString()));
            writer.print(',');
            writer.print(csvEscape(c.getUser() != null ? c.getUser().getName() : ""));
            writer.print(',');
            writer.print(csvEscape(c.getUser() != null ? c.getUser().getEmail() : ""));
            writer.print(',');
            writer.print(csvEscape(c.getTitle()));
            writer.print(',');
            writer.print(csvEscape(c.getExpenseType() != null ? c.getExpenseType().name() : ""));
            writer.print(',');
            writer.print(c.getAmount() != null ? c.getAmount().toPlainString() : "0");
            writer.print(',');
            writer.print(c.getExpenseDate() != null ? c.getExpenseDate().format(dateFmt) : "");
            writer.print(',');
            writer.print(csvEscape(c.getStatus() != null ? c.getStatus().name() : ""));
            writer.print(',');
            writer.print(c.getCreatedAt() != null ? c.getCreatedAt().format(dateTimeFmt) : "");
            writer.print(',');
            writer.print(csvEscape(c.getReviewedBy() != null ? c.getReviewedBy().getName() : ""));
            writer.print(',');
            writer.print(c.getReviewedAt() != null ? c.getReviewedAt().format(dateTimeFmt) : "");
            writer.print(',');
            writer.println(csvEscape(c.getAdminComment() != null ? c.getAdminComment() : ""));
        }

        writer.flush();
        log.info("CSV export streamed — {} claims written", claims.size());
    }

        @Override
        @Transactional(readOnly = true)
        public void emailClaimsCsvReport(String email, String status, LocalDate from, LocalDate to) {
                log.info("Emailing CSV report — to: {}, status: {}, from: {}, to: {}", email, status, from, to);

                ByteArrayOutputStream out = new ByteArrayOutputStream();
                streamClaimsCsv(status, from, to, out);

                String datePart = LocalDate.now(ZoneOffset.UTC).format(DateTimeFormatter.BASIC_ISO_DATE);
                String fileName = "claims-report-" + datePart + ".csv";
                String subject = "Expense Claims Report — " + datePart;

                String htmlBody = """
                                <html>
                                    <body style=\"font-family:Segoe UI,Arial,sans-serif;color:#1f2937;\">
                                        <p>Hello,</p>
                                        <p>Your requested expense claims report is attached as a CSV file.</p>
                                        <p style=\"margin-top:16px;color:#6b7280;font-size:12px;\">Generated by Employee Expense Reimbursement System</p>
                                    </body>
                                </html>
                                """;

                emailService.sendHtmlEmailWithAttachment(
                                email,
                                subject,
                                htmlBody,
                                fileName,
                                out.toByteArray(),
                                "text/csv");

                log.info("CSV report email dispatched — to: {}, file: {}", email, fileName);
        }

        /**
         * Returns the authenticated employee's claims as a CSV report emailed to them.
         */
        @Override
        @Transactional(readOnly = true)
        @SuppressWarnings("null")
        public void emailEmployeeClaimsCsvReport(UUID userId, String email, ExpenseClaimSearchCriteria criteria) {
                log.info("Emailing employee CSV report — userId: {}, criteria: {}", userId, criteria);

                // Fetch user to get email and name
                User user = userRepository.findById(userId)
                        .orElseThrow(() -> new ResourceNotFoundException("User", userId));

                // Use the authenticated user's email from the database
                String recipientEmail = user.getEmail();

                ByteArrayOutputStream out = new ByteArrayOutputStream();
                streamEmployeeClaimsCsv(userId, criteria, out);

                String datePart = LocalDate.now(ZoneOffset.UTC).format(DateTimeFormatter.BASIC_ISO_DATE);
                String fileName = "my-expense-claims-" + datePart + ".csv";
                String subject = "Your Expense Claims Report — " + datePart;

                String htmlBody = String.format("""
                                <html>
                                    <body style=\"font-family:Segoe UI,Arial,sans-serif;color:#1f2937;\">
                                        <p>Hello %s,</p>
                                        <p>Your requested expense claims report is attached as a CSV file.</p>
                                        <p>This report contains all your expense claims based on your selected filters.</p>
                                        <p style=\"margin-top:16px;color:#6b7280;font-size:12px;\">
                                            Generated by Employee Expense Reimbursement System<br/>
                                            If you did not request this report, please contact your administrator.
                                        </p>
                                    </body>
                                </html>
                                """, user.getName());

                emailService.sendHtmlEmailWithAttachment(
                                recipientEmail,
                                subject,
                                htmlBody,
                                fileName,
                                out.toByteArray(),
                                "text/csv");

                log.info("Employee CSV report email dispatched — userId: {}, to: {}, file: {}", userId, recipientEmail, fileName);
        }

        /**
         * Streams employee's claims as CSV to the output stream.
         * Only includes claims belonging to the specified user.
         * Applies filters from search criteria using repository specifications.
         */
        private void streamEmployeeClaimsCsv(UUID userId, ExpenseClaimSearchCriteria criteria, OutputStream out) {
                // Build specification using repository layer instead of manual JPQL
                ExpenseClaimSearchCriteria safeCriteria = 
                    criteria != null ? criteria : ExpenseClaimSearchCriteria.builder().build();

                Specification<ExpenseClaim> spec = Specification.where(
                        ExpenseClaimSpecifications.fetchRelations())
                        .and(ExpenseClaimSpecifications.belongsToUser(userId));

                spec = addIfNotNull(spec, ExpenseClaimSpecifications.search(safeCriteria.getSearch()));
                spec = addIfNotNull(spec, ExpenseClaimSpecifications.status(safeCriteria.getStatus()));
                spec = addIfNotNull(spec, ExpenseClaimSpecifications.expenseType(safeCriteria.getExpenseType()));
                spec = addIfNotNull(spec, ExpenseClaimSpecifications.amountRange(
                        safeCriteria.getMinAmount(), safeCriteria.getMaxAmount()));
                spec = addIfNotNull(spec, ExpenseClaimSpecifications.expenseDateRange(
                        safeCriteria.getStartDate(), safeCriteria.getEndDate()));

                // Fetch claims using repository specification executor with sorting
                Sort sort = Sort.by(Sort.Direction.DESC, "createdAt");
                List<ExpenseClaim> claims = claimRepository.findAll(spec, sort);

                PrintWriter writer = new PrintWriter(new OutputStreamWriter(out, StandardCharsets.UTF_8));

                // Header
                writer.println("S.No,Title,Description,Category,Amount,Expense Date,Status,Submitted At,Reviewed By,Reviewed At,Admin Comment");

                DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
                DateTimeFormatter dateTimeFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

                int serialNumber = 1;
                for (ExpenseClaim c : claims) {
                        writer.print(serialNumber++);
                        writer.print(',');
                        writer.print(csvEscape(c.getTitle()));
                        writer.print(',');
                        writer.print(csvEscape(c.getDescription() != null ? c.getDescription() : ""));
                        writer.print(',');
                        writer.print(csvEscape(c.getExpenseType() != null ? c.getExpenseType().name() : ""));
                        writer.print(',');
                        writer.print(c.getAmount() != null ? c.getAmount().toPlainString() : "0");
                        writer.print(',');
                        writer.print(c.getExpenseDate() != null ? c.getExpenseDate().format(dateFmt) : "");
                        writer.print(',');
                        writer.print(csvEscape(c.getStatus() != null ? c.getStatus().name() : ""));
                        writer.print(',');
                        writer.print(c.getCreatedAt() != null ? c.getCreatedAt().format(dateTimeFmt) : "");
                        writer.print(',');
                        writer.print(csvEscape(c.getReviewedBy() != null ? c.getReviewedBy().getName() : ""));
                        writer.print(',');
                        writer.print(c.getReviewedAt() != null ? c.getReviewedAt().format(dateTimeFmt) : "");
                        writer.print(',');
                        writer.println(csvEscape(c.getAdminComment() != null ? c.getAdminComment() : ""));
                }

                writer.flush();
        }

    // ── Private helpers ─────────────────────────────────────────────────

    private BigDecimal sumAmountByStatus(ClaimStatus status) {
        Object result = entityManager.createQuery(
                        "SELECT COALESCE(SUM(c.amount), 0) FROM ExpenseClaim c WHERE c.status = :status")
                .setParameter("status", status)
                .getSingleResult();
        return toBigDecimal(result);
    }

    private double getAvgApprovalTimeHours() {
        try {
            Object result = entityManager.createNativeQuery(
                            "SELECT AVG(EXTRACT(EPOCH FROM (reviewed_at - created_at)) / 3600.0) " +
                                    "FROM expense_claims WHERE status IN ('APPROVED','REJECTED') AND reviewed_at IS NOT NULL")
                    .getSingleResult();
            return result != null ? ((Number) result).doubleValue() : 0.0;
        } catch (Exception e) {
            log.warn("Failed to compute avg approval time", e);
            return 0.0;
        }
    }

    private static long toLong(Object obj) {
        return obj instanceof Number n ? n.longValue() : 0L;
    }

    private static BigDecimal toBigDecimal(Object obj) {
        if (obj instanceof BigDecimal bd) return bd;
        if (obj instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        return BigDecimal.ZERO;
    }

    private static String csvEscape(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private static ClaimStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return ClaimStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid status filter: " + status);
        }
    }

    /**
     * Helper to combine specifications conditionally, adding {@code other} to {@code base}
     * if {@code other} is not null.
     */
    private Specification<ExpenseClaim> addIfNotNull(Specification<ExpenseClaim> base,
                                                     Specification<ExpenseClaim> other) {
        return other == null ? base : base.and(other);
    }
}
