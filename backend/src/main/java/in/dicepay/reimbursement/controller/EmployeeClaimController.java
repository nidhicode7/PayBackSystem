package in.dicepay.reimbursement.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import in.dicepay.reimbursement.dto.ExpenseClaimRequestDTO;
import in.dicepay.reimbursement.dto.ExpenseClaimResponseDTO;
import in.dicepay.reimbursement.dto.ExpenseClaimSearchCriteria;
import in.dicepay.reimbursement.dto.ExpenseClaimSummaryDTO;
import in.dicepay.reimbursement.dto.ExpenseDashboardSummaryDTO;
import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.enums.ExpenseCategory;
import in.dicepay.reimbursement.security.SecurityUtils;
import in.dicepay.reimbursement.service.ExpenseClaimService;
import in.dicepay.reimbursement.service.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * REST controller for employee-level expense-claim operations.
 *
 * <h3>Endpoints</h3>
 * <ul>
 * <li>{@code POST /claims} — Create a new expense claim (with optional receipt
 * upload)</li>
 * <li>{@code GET  /claims/my} — List the logged-in employee's claims
 * (paginated, filterable)</li>
 * <li>{@code GET  /claims/my/{claimId}} — Get detailed info for a single claim
 * owned by the employee</li>
 * </ul>
 *
 * <ul>
 * <li><b>Thin controller</b> — delegates entirely to
 * {@link ExpenseClaimService};
 * no business logic here.</li>
 * <li><b>Constructor injection</b> — final field injected via Lombok
 * {@code @RequiredArgsConstructor} for immutability and testability.</li>
 * <li><b>Structured logging</b> — logs incoming parameters for
 * observability.</li>
 * <li><b>Validation at the boundary</b> — {@code @Valid} triggers Bean
 * Validation
 * on the request part; {@code @Validated} enables method-level constraint
 * validation on path/query params.</li>
 * <li><b>Multipart form data</b> — claim creation accepts both JSON metadata
 * and
 * a binary receipt file in a single request using
 * {@code multipart/form-data}.</li>
 * </ul>
 *
 * <h3>Security note</h3>
 * <p>
 * The authenticated employee's identity is extracted from the JWT token
 * by the security filter chain and made available via
 * {@link SecurityUtils#getAuthenticatedUserId()}. The service layer
 * independently verifies the user exists and is active.
 * </p>
 */
@Slf4j
@Validated
@RestController
@RequestMapping("/claims")
@RequiredArgsConstructor
public class EmployeeClaimController {

    private static final String DEFAULT_PAGE = "0";
    private static final String DEFAULT_SIZE = "20";
    private static final int MAX_PAGE_SIZE = 100;
    private static final String DEFAULT_SORT_FIELD = "createdAt";
    private static final String DEFAULT_SORT_ORDER = "desc";
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
      "id",
      "expenseType",
      "amount",
      "expenseDate",
      "status",
      "createdAt");

    private final ExpenseClaimService expenseClaimService;
    private final ReportService reportService;

    // ==================================================================
    // POST /claims — Create a new expense claim
    // ==================================================================

    /**
    * Creates a new expense claim for the authenticated employee.
    *
    * <p>
    * Accepts {@code multipart/form-data} with two parts:
    * </p>
    * <ul>
    * <li>{@code claim} — JSON object with claim details (validated)</li>
    * <li>{@code receipt} — optional binary file (JPEG, PNG, GIF, WebP, PDF; max 5
    * MB)</li>
    * </ul>
    *
    * <p>
    * The claim always starts in {@code PENDING} status. The receipt file
    * (if provided) is stored on the local filesystem and its path is saved
    * in the database.
    * </p>
    *
    * @param requestDTO the claim details (validated via Bean Validation)
    * @param receipt    optional receipt attachment
    * @return 201 Created with the created claim DTO
    */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ExpenseClaimResponseDTO> createClaim(
      @Valid @RequestPart("claim") ExpenseClaimRequestDTO requestDTO,
      @RequestPart(value = "receipt", required = false) MultipartFile receipt) {

    UUID userId = SecurityUtils.getAuthenticatedUserId();

    log.info("POST /claims — userId: {}, expenseType: {}, amount: {}",
        userId, requestDTO.getExpenseType(), requestDTO.getAmount());

    ExpenseClaimResponseDTO created = expenseClaimService.createClaim(requestDTO, receipt, userId);

    return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // ==================================================================
    // GET /claims/my — List employee's own claims
    // ==================================================================

    /**
    * Returns a paginated list of claims submitted by the authenticated employee.
    *
    * <p>
    * Supports optional filtering by {@code status} and pagination via
    * {@code page} / {@code size} query parameters. Results are sorted by
    * creation date (newest first) by default.
    * </p>
    *
    * <p>
    * Business rule: claims are only visible to the submitter — the service
    * layer enforces ownership by scoping the query to the employee's ID.
    * </p>
    *
    * @param status optional filter (PENDING, APPROVED, REJECTED,
    *               REQUEST_FOR_REOPENING)
    * @param page   zero-based page index (default 0)
    * @param size   page size (default 20, max 100)
    * @return 200 OK with a page of the employee's claim DTOs
    */
    @GetMapping("/my")
    public ResponseEntity<Page<ExpenseClaimSummaryDTO>> getMyClaims(
      @RequestParam(value = "page", defaultValue = DEFAULT_PAGE) int page,
      @RequestParam(value = "size", defaultValue = DEFAULT_SIZE) int size,
      @RequestParam(value = "sortBy", required = false) List<String> sortBy,
      @RequestParam(value = "sortOrder", required = false) List<String> sortOrder,
      @RequestParam(value = "search", required = false) String search,
      @RequestParam(value = "status", required = false) ClaimStatus status,
      @RequestParam(value = "expenseType", required = false) ExpenseCategory expenseType,
      @RequestParam(value = "minAmount", required = false) BigDecimal minAmount,
      @RequestParam(value = "maxAmount", required = false) BigDecimal maxAmount,
      @RequestParam(value = "startDate", required = false) LocalDate startDate,
      @RequestParam(value = "endDate", required = false) LocalDate endDate) {

    UUID userId = SecurityUtils.getAuthenticatedUserId();

    int clampedSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);

    Sort sort = buildSort(sortBy, sortOrder);

    log.info("GET /claims/my — userId: {}, page: {}, size: {}, sort: {}, status: {}, expenseType: {}, search: {}",
        userId, page, clampedSize, sort, status, expenseType, search);

    Pageable pageable = PageRequest.of(
        Math.max(page, 0),
        clampedSize,
        Objects.requireNonNull(sort, "Sort must not be null"));

    // Use criteria builder
    ExpenseClaimSearchCriteria criteria = ExpenseClaimSearchCriteria.builder()
        .search(search)
        .status(status)
        .expenseType(expenseType)
        .minAmount(minAmount)
        .maxAmount(maxAmount)
        .startDate(startDate)
        .endDate(endDate)
        .build();

    Page<ExpenseClaimSummaryDTO> claims = expenseClaimService.getMyClaimsPage(userId, criteria, pageable);

    return ResponseEntity.ok(claims);
    }

    // ==================================================================
    // GET /claims/my/{claimId} — Get detailed claim info
    // ==================================================================

    /**
    * Returns detailed information for a single claim owned by the authenticated
    * employee.
    *
    * <p>
    * Business rules:
    * </p>
    * <ul>
    * <li>Claims are only visible to the submitter — returns 404 if the claim
    * does not belong to this employee (prevents IDOR)</li>
    * <li>Admin comments are shown only if the claim has been reviewed
    * (status is APPROVED, REJECTED, or REQUEST_FOR_REOPENING — not PENDING)</li>
    * </ul>
    *
    * @param claimId the claim's UUID
    * @return 200 OK with the claim DTO, or 404 if not found or not owned
    */
    @GetMapping("/my/{claimId}")
    public ResponseEntity<ExpenseClaimResponseDTO> getMyClaimById(
      @PathVariable UUID claimId) {

    UUID userId = SecurityUtils.getAuthenticatedUserId();

    log.info("GET /claims/my/{} — userId: {}", claimId, userId);

    ExpenseClaimResponseDTO claim = expenseClaimService.getMyClaimById(claimId, userId);

    return ResponseEntity.ok(claim);
    }

    // ==================================================================
    // GET /claims/my/summary — Dashboard summary
    // ==================================================================

    /**
    * Returns dashboard summary metrics for the authenticated employee.
    *
    * @return 200 OK with summary totals and monthly aggregates
    */
    @GetMapping("/my/summary")
    public ResponseEntity<ExpenseDashboardSummaryDTO> getMyDashboardSummary() {
    UUID userId = SecurityUtils.getAuthenticatedUserId();

    log.info("GET /claims/my/summary — userId: {}", userId);

    ExpenseDashboardSummaryDTO summary = expenseClaimService.getMyDashboardSummary(userId);
    return ResponseEntity.ok(summary);
    }

    private Sort buildSort(List<String> sortBy, List<String> sortOrder) {
    List<String> requestedFields = (sortBy == null || sortBy.isEmpty())
        ? List.of(DEFAULT_SORT_FIELD)
        : sortBy;

    List<Sort.Order> orders = new ArrayList<>();

    for (int i = 0; i < requestedFields.size(); i++) {
      String field = requestedFields.get(i);
      if (!ALLOWED_SORT_FIELDS.contains(field)) {
        continue;
      }

      Sort.Direction direction = resolveDirection(sortOrder, i);
      orders.add(new Sort.Order(direction,
          Objects.requireNonNull(field, "Sort field must not be null")));
    }

    if (orders.isEmpty()) {
      orders.add(new Sort.Order(resolveDirection(sortOrder, 0), DEFAULT_SORT_FIELD));
    }

    return Sort.by(orders);
    }

    private Sort.Direction resolveDirection(List<String> sortOrder, int index) {
    if (sortOrder == null || sortOrder.isEmpty()) {
      return Sort.Direction.fromOptionalString(DEFAULT_SORT_ORDER)
          .orElse(Sort.Direction.DESC);
    }

    String candidate = sortOrder.size() == 1
        ? sortOrder.get(0)
        : sortOrder.get(Math.min(index, sortOrder.size() - 1));

    return Sort.Direction
        .fromOptionalString(Objects.requireNonNull(candidate,
            "Sort order candidate must not be null"))
        .orElse(Sort.Direction.fromOptionalString(DEFAULT_SORT_ORDER)
            .orElse(Sort.Direction.DESC));
    }

    // ==================================================================
    // PUT /claims/my/{claimId} — Update an existing expense claim
    // ==================================================================

    /**
    * Updates an existing expense claim for the authenticated employee.
    *
    * <p>
    * Accepts {@code multipart/form-data} with two parts:
    * </p>
    * <ul>
    * <li>{@code claim} — JSON object with updated claim details (validated)</li>
    * <li>{@code receipt} — optional binary file to replace the receipt</li>
    * </ul>
    *
    * @param claimId    the claim's UUID
    * @param requestDTO the updated claim details
    * @param receipt    optional new receipt file
    * @return 200 OK with the updated claim DTO
    */
    @PutMapping(value = "/my/{claimId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ExpenseClaimResponseDTO> updateClaim(
      @PathVariable UUID claimId,
      @Valid @RequestPart("claim") ExpenseClaimRequestDTO requestDTO,
      @RequestPart(value = "receipt", required = false) MultipartFile receipt) {

    UUID userId = SecurityUtils.getAuthenticatedUserId();

    log.info("PUT /claims/my/{} - userId: {}", claimId, userId);
    ExpenseClaimResponseDTO updatedClaim = expenseClaimService.updateClaimResponseDTO(claimId, requestDTO,
        receipt, userId);

    return ResponseEntity.ok(updatedClaim);
    }

    // ==================================================================
    // DELETE /claims/my/{claimId} — Delete an existing expense claim
    // ==================================================================

    /**
    * Deletes an expense claim owned by the authenticated employee.
    *
    * <p>
    * Business rule: claims can only be deleted by the employee who submitted them.
    * </p>
    *
    * @param claimId the claim's UUID
    * @return 204 No Content on success
    */
    @DeleteMapping("/my/{claimId}")
    public ResponseEntity<Void> deleteClaim(
      @PathVariable UUID claimId) {

    UUID userId = SecurityUtils.getAuthenticatedUserId();

    log.info("DELETE /claims/my/{} - userId: {}", claimId, userId);

    expenseClaimService.deleteClaim(claimId, userId);

    return ResponseEntity.noContent().build();
    }

    // ==================================================================
    // PUT /claims/my/{claimId}/request-reopen — Request reopening
    // ==================================================================

    /**
    * Requests reopening of a REJECTED expense claim.
    *
    * <p>
    * Business rules:
    * </p>
    * <ul>
    * <li>Only the claim owner can request reopening</li>
    * <li>Only REJECTED claims can be requested for reopening</li>
    * <li>Sets status to REQUEST_FOR_REOPENING, preserving the reviewer
    * info from the original rejection</li>
    * </ul>
    *
    * @param claimId the claim's UUID
    * @return 200 OK with the updated claim DTO
    */
    @PutMapping("/my/{claimId}/request-reopen")
    public ResponseEntity<ExpenseClaimResponseDTO> requestReopenClaim(
      @PathVariable UUID claimId) {

    UUID userId = SecurityUtils.getAuthenticatedUserId();

    log.info("PUT /claims/my/{}/request-reopen — userId: {}", claimId, userId);

    ExpenseClaimResponseDTO claim = expenseClaimService.requestReopenClaim(claimId, userId);

    return ResponseEntity.ok(claim);
    }

    // ==================================================================
    // POST /claims/my/export — Export employee's claims to email
    // ==================================================================

    /**
    * Generates a CSV report of the employee's claims and sends it via email.
    *
    * <p>
    * Business rules:
    * </p>
    * <ul>
    * <li>Only includes claims belonging to the authenticated employee</li>
    * <li>Email is sent to the authenticated user's registered email address</li>
    * <li>Supports filtering by status, category, amount range, date range, and search term</li>
    * </ul>
    *
    * @param search optional search term
    * @param status optional status filter (PENDING, APPROVED, REJECTED,
    *               REQUEST_FOR_REOPENING)
    * @param expenseType optional expense category filter
    * @param minAmount optional minimum amount filter
    * @param maxAmount optional maximum amount filter
    * @param startDate optional start date filter
    * @param endDate optional end date filter
    * @return 200 OK with success message
    */
    @PostMapping("/my/export")
    public ResponseEntity<?> exportMyClaims(
      @RequestParam(value = "search", required = false) String search,
      @RequestParam(value = "status", required = false) ClaimStatus status,
      @RequestParam(value = "expenseType", required = false) ExpenseCategory expenseType,
      @RequestParam(value = "minAmount", required = false) BigDecimal minAmount,
      @RequestParam(value = "maxAmount", required = false) BigDecimal maxAmount,
      @RequestParam(value = "startDate", required = false) LocalDate startDate,
      @RequestParam(value = "endDate", required = false) LocalDate endDate) {

    UUID userId = SecurityUtils.getAuthenticatedUserId();

    log.info("POST /claims/my/export — userId: {}, status: {}, expenseType: {}, search: {}",
        userId, status, expenseType, search);

    ExpenseClaimSearchCriteria criteria = ExpenseClaimSearchCriteria.builder()
        .search(search)
        .status(status)
        .expenseType(expenseType)
        .minAmount(minAmount)
        .maxAmount(maxAmount)
        .startDate(startDate)
        .endDate(endDate)
        .build();

    reportService.emailEmployeeClaimsCsvReport(userId, null, criteria);

    return ResponseEntity.ok(java.util.Map.of(
        "message",
        "Your expense report is being generated and will be sent to your email shortly"));
    }
}