package in.dicepay.reimbursement.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import in.dicepay.reimbursement.dto.DashboardStatsDTO;
import in.dicepay.reimbursement.dto.ExpenseClaimResponseDTO;
import in.dicepay.reimbursement.dto.ExpenseClaimReviewDTO;
import in.dicepay.reimbursement.dto.WeeklyClaimStatsDTO;
import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.enums.ExpenseCategory;
import in.dicepay.reimbursement.security.SecurityUtils;
import in.dicepay.reimbursement.service.ExpenseClaimService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * REST controller for admin-level expense-claim operations.
 *
 * <h3>Endpoints</h3>
 * <ul>
 *   <li>{@code GET  /admin/claims}                — List all claims (paginated, filterable by status, searchable)</li>
 *   <li>{@code GET  /admin/claims/weekly-stats}    — Weekly claim counts for sparkline chart</li>
 *   <li>{@code GET  /admin/claims/{claimId}}       — Get a single claim by ID</li>
 *   <li>{@code PUT  /admin/claims/{claimId}}       — Approve/Reject a PENDING claim</li>
 * </ul>
 *
 * <ul>
 *   <li><b>Thin controller</b> — no business logic here; delegates entirely to
 *       {@link ExpenseClaimService}. The controller is only responsible for
 *       HTTP concerns: extracting parameters, calling the service, and
 *       returning the appropriate HTTP status.</li>
 *   <li><b>Constructor injection</b> — final field injected via Lombok
 *       {@code @RequiredArgsConstructor} for immutability and testability.</li>
 *   <li><b>Validation at the boundary</b> — {@code @Valid} triggers Bean
 *       Validation on the request body; {@code @Validated} enables method-level
 *       constraint validation on path/query params.</li>
 * </ul>
 *
 * <h3>Security note</h3>
 * <p>The authenticated admin's identity is extracted from the JWT token
 * by the security filter chain and made available via
 * {@link SecurityUtils#getAuthenticatedUserId()}. The service layer
 * independently verifies that the user has the ADMIN role.</p>
 */
@Slf4j
@Validated
@RestController
@RequestMapping("/admin/claims")
@RequiredArgsConstructor
public class AdminClaimController {

    private static final String DEFAULT_PAGE = "0";
    private static final String DEFAULT_SIZE = "20";
    private static final int MAX_PAGE_SIZE = 100;
    private static final String DEFAULT_SORT_FIELD = "createdAt";

    private final ExpenseClaimService expenseClaimService;

    // ==================================================================
    // GET /admin/claims — List all claims (with advanced filtering)
    // ==================================================================

    /**
     * Returns a paginated list of all expense claims with advanced filtering.
     *
     * <p>Supports filtering by {@code status}, {@code expenseType},
     * {@code minAmount}/{@code maxAmount}, {@code startDate}/{@code endDate},
     * and text search via {@code search}. Pagination via
     * {@code page}/{@code size}, sorting via {@code sortBy}/{@code sortOrder}.
     * All filters use Spring Data JPA Specifications for efficient dynamic
     * query construction.</p>
     *
     * @param status      optional status filter (PENDING, APPROVED, REJECTED, REQUEST_FOR_REOPENING)
     * @param expenseType optional expense category filter (TRAVEL, MEALS, SUPPLIES)
     * @param search      optional text search across employee name, title, description
     * @param minAmount   optional minimum claim amount
     * @param maxAmount   optional maximum claim amount
     * @param startDate   optional expense date range start (ISO format: yyyy-MM-dd)
     * @param endDate     optional expense date range end (ISO format: yyyy-MM-dd)
     * @param sortBy      sort field (default: createdAt). Allowed: createdAt, amount, expenseDate, title
     * @param sortOrder   sort direction (default: desc). Allowed: asc, desc
     * @param page        zero-based page index (default 0)
     * @param size        page size (default 20, max 100)
     * @return 200 OK with a page of claim DTOs
     */
    @GetMapping
    public ResponseEntity<Page<ExpenseClaimResponseDTO>> listAllClaims(
            @RequestParam(value = "status", required = false) ClaimStatus status,
            @RequestParam(value = "expenseType", required = false) ExpenseCategory expenseType,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "minAmount", required = false) BigDecimal minAmount,
            @RequestParam(value = "maxAmount", required = false) BigDecimal maxAmount,
            @RequestParam(value = "startDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(value = "endDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(value = "sortBy", defaultValue = DEFAULT_SORT_FIELD) String sortBy,
            @RequestParam(value = "sortOrder", defaultValue = "desc") String sortOrder,
            @RequestParam(value = "page", defaultValue = DEFAULT_PAGE) int page,
            @RequestParam(value = "size", defaultValue = DEFAULT_SIZE) int size) {

        // Clamp page size to prevent excessively large queries
        int clampedSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);

        // Whitelist sortable fields
        String safeSortField = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : DEFAULT_SORT_FIELD;
        Sort.Direction direction = "asc".equalsIgnoreCase(sortOrder)
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;

        log.info("GET /admin/claims — status: {}, expenseType: {}, search: '{}', "
                        + "amount: [{}-{}], date: [{}-{}], sortBy: {}, sortOrder: {}, page: {}, size: {}",
                status, expenseType, search, minAmount, maxAmount,
                startDate, endDate, safeSortField, direction, page, clampedSize);

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                clampedSize,
                Sort.by(direction, safeSortField));

        Page<ExpenseClaimResponseDTO> claims = expenseClaimService.getAllClaimsFiltered(
                status, expenseType, minAmount, maxAmount, startDate, endDate, search, pageable);

        return ResponseEntity.ok(claims);
    }

    /** Allowed sort fields for the admin claims list. */
    private static final java.util.Set<String> ALLOWED_SORT_FIELDS = java.util.Set.of(
            "createdAt", "amount", "expenseDate", "title", "status", "expenseType"
    );

    // ==================================================================
    // GET /admin/claims/stats — Dashboard aggregate stats
    // ==================================================================

    /**
     * Returns aggregate dashboard statistics.
     *
     * <p>Provides total claim count, per-status counts (pending, approved,
     * rejected), and the sum of all claim amounts. Used by the admin
     * dashboard stats cards.</p>
     *
     * @return 200 OK with dashboard stats DTO
     */
    @GetMapping("/stats")
    public ResponseEntity<DashboardStatsDTO> getDashboardStats() {
        log.info("GET /admin/claims/stats");
        DashboardStatsDTO stats = expenseClaimService.getDashboardStats();
        return ResponseEntity.ok(stats);
    }

    // ==================================================================
    // GET /admin/claims/weekly-stats — Weekly claim counts for chart
    // ==================================================================

    /**
     * Returns claim counts bucketed by day of the week (Mon–Sun).
     *
     * <p>Used by the admin dashboard sparkline chart. The {@code weekOffset}
     * parameter controls which week to query: 0 = current week,
     * 1 = last week, etc.</p>
     *
     * @param weekOffset how many weeks back from current (default 0)
     * @return 200 OK with day-by-day claim counts
     */
    @GetMapping("/weekly-stats")
    public ResponseEntity<WeeklyClaimStatsDTO> getWeeklyStats(
            @RequestParam(value = "weekOffset", defaultValue = "0") int weekOffset) {

        log.info("GET /admin/claims/weekly-stats — weekOffset: {}", weekOffset);

        WeeklyClaimStatsDTO stats = expenseClaimService.getWeeklyStats(Math.max(weekOffset, 0));

        return ResponseEntity.ok(stats);
    }

    // ==================================================================
    // GET /admin/claims/{claimId} — Get a single claim
    // ==================================================================

    /**
     * Returns a single expense claim by its UUID.
     *
     * @param claimId the claim's primary key
     * @return 200 OK with the claim DTO, or 404 if not found
     */
    @GetMapping("/{claimId}")
    public ResponseEntity<ExpenseClaimResponseDTO> getClaimById(
            @PathVariable UUID claimId) {

        log.info("GET /admin/claims/{} ", claimId);

        ExpenseClaimResponseDTO claim = expenseClaimService.getClaimById(claimId);
        return ResponseEntity.ok(claim);
    }

    // ==================================================================
    // PUT /admin/claims/{claimId} — Approve / Reject a claim
    // ==================================================================

    /**
     * Reviews (approves, rejects, or requests reopening of) a PENDING expense claim.
     *
     * <h4>Request body ({@link ExpenseClaimReviewDTO})</h4>
     * <ul>
     *   <li>{@code status} — APPROVED, REJECTED, or REQUEST_FOR_REOPENING (validated by {@code @ValidClaimReviewStatus})</li>
     *   <li>{@code adminComment} — optional comment (max 500 chars)</li>
     * </ul>
     *
     * <h4>Business rules</h4>
     * <ul>
     *   <li>Only PENDING or REQUEST_FOR_REOPENING claims can be reviewed</li>
     *   <li>Once reviewed to APPROVED/REJECTED, the status cannot be changed (idempotency guard)</li>
     *   <li>The reviewer must be an active user with the ADMIN role</li>
     * </ul>
     *
     * @param claimId    the claim to review (from URL path)
     * @param reviewDTO  the review decision and optional comment
     * @return 200 OK with the updated claim DTO
     */
    @PutMapping("/{claimId}")
    public ResponseEntity<ExpenseClaimResponseDTO> reviewClaim(
            @PathVariable UUID claimId,
            @Valid @RequestBody ExpenseClaimReviewDTO reviewDTO) {

        UUID adminId = SecurityUtils.getAuthenticatedUserId();

        log.info("PUT /admin/claims/{} — adminId: {}, targetStatus: {}",
                claimId, adminId, reviewDTO.getStatus());

        ExpenseClaimResponseDTO updatedClaim =
                expenseClaimService.reviewClaim(claimId, reviewDTO, adminId);

        return ResponseEntity.ok(updatedClaim);
    }
}
