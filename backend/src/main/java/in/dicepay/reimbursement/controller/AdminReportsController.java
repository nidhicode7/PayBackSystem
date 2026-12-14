package in.dicepay.reimbursement.controller;

import in.dicepay.reimbursement.dto.report.AnalyticsDTO;
import in.dicepay.reimbursement.dto.report.CategoryBreakdownDTO;
import in.dicepay.reimbursement.dto.report.ReportEmailRequestDTO;
import in.dicepay.reimbursement.dto.report.ReportSummaryDTO;
import in.dicepay.reimbursement.dto.report.TopClaimantDTO;
import in.dicepay.reimbursement.dto.report.TrendDataPointDTO;
import in.dicepay.reimbursement.service.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * REST controller for admin report & analytics endpoints.
 *
 * <p>All endpoints are under {@code /admin/reports} and are secured
 * to ADMIN role via the security configuration ({@code /admin/**}).</p>
 *
 * <h3>Endpoints</h3>
 * <ul>
 *   <li>{@code GET /admin/reports/summary}           — KPI summary</li>
 *   <li>{@code GET /admin/reports/analytics}          — Operational analytics (SLA, distribution, reopen, MoM)</li>
 *   <li>{@code GET /admin/reports/trends}             — Monthly trends</li>
 *   <li>{@code GET /admin/reports/category-breakdown} — By expense category</li>
 *   <li>{@code GET /admin/reports/top-claimants}      — Top claimants by amount</li>
 *   <li>{@code GET /admin/reports/export/csv}         — Streaming CSV export</li>
 * </ul>
 */
@Slf4j
@RestController
@RequestMapping("/admin/reports")
@RequiredArgsConstructor
public class AdminReportsController {

    private final ReportService reportService;

    /**
     * High-level KPI summary for the reports dashboard.
     */
    @GetMapping("/summary")
    public ResponseEntity<ReportSummaryDTO> getSummary() {
        log.info("GET /admin/reports/summary");
        return ResponseEntity.ok(reportService.getSummary());
    }

    /**
     * Operational analytics: SLA/aging, approval-time distribution,
     * reopen insights, and month-over-month comparison.
     */
    @GetMapping("/analytics")
    public ResponseEntity<AnalyticsDTO> getAnalytics() {
        log.info("GET /admin/reports/analytics");
        return ResponseEntity.ok(reportService.getAnalytics());
    }

    /**
     * Monthly trends for charts.
     *
     * @param months number of months to look back (default 12, max 24)
     */
    @GetMapping("/trends")
    public ResponseEntity<List<TrendDataPointDTO>> getTrends(
            @RequestParam(value = "months", defaultValue = "12") int months) {
        log.info("GET /admin/reports/trends — months: {}", months);
        return ResponseEntity.ok(reportService.getMonthlyTrends(months));
    }

    /**
     * Breakdown of claims by expense category.
     */
    @GetMapping("/category-breakdown")
    public ResponseEntity<List<CategoryBreakdownDTO>> getCategoryBreakdown(
            @RequestParam(value = "from", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(value = "to", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        log.info("GET /admin/reports/category-breakdown — from: {}, to: {}", from, to);
        return ResponseEntity.ok(reportService.getCategoryBreakdown(from, to));
    }

    /**
     * Top claimants by total claimed amount.
     */
    @GetMapping("/top-claimants")
    public ResponseEntity<List<TopClaimantDTO>> getTopClaimants(
            @RequestParam(value = "limit", defaultValue = "10") int limit,
            @RequestParam(value = "from", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(value = "to", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        log.info("GET /admin/reports/top-claimants — limit: {}, from: {}, to: {}", limit, from, to);
        return ResponseEntity.ok(reportService.getTopClaimants(limit, from, to));
    }

    /**
     * Streams all matching claims as a CSV file download.
     * Uses {@link StreamingResponseBody} to avoid memory issues with large datasets.
     */
    @GetMapping("/export/csv")
    public ResponseEntity<StreamingResponseBody> exportCsv(
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "from", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(value = "to", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

        log.info("GET /admin/reports/export/csv — status: {}, from: {}, to: {}", status, from, to);

        String filename = "claims-report-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + ".csv";

        StreamingResponseBody stream = out -> reportService.streamClaimsCsv(status, from, to, out);

        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"");
        headers.setContentType(MediaType.parseMediaType("text/csv; charset=UTF-8"));

        return ResponseEntity.ok().headers(headers).body(stream);
    }

    /**
     * Generates CSV report and sends it to an email address.
     */
    @PostMapping("/email")
    public ResponseEntity<Map<String, String>> emailCsvReport(@Valid @RequestBody ReportEmailRequestDTO request) {
        log.info("POST /admin/reports/email — to: {}, status: {}, from: {}, to: {}",
                request.getEmail(), request.getStatus(), request.getFrom(), request.getTo());

        reportService.emailClaimsCsvReport(
                request.getEmail(),
                request.getStatus(),
                request.getFrom(),
                request.getTo());

        return ResponseEntity.ok(Map.of("message", "Report sent successfully"));
    }
}
