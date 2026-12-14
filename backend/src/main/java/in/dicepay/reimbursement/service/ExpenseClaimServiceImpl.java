package in.dicepay.reimbursement.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import in.dicepay.reimbursement.config.AppProperties;
import in.dicepay.reimbursement.common.BadRequestException;
import in.dicepay.reimbursement.common.BusinessException;
import in.dicepay.reimbursement.common.ConflictException;
import in.dicepay.reimbursement.common.ForbiddenActionException;
import in.dicepay.reimbursement.common.ResourceNotFoundException;
import in.dicepay.reimbursement.dto.DashboardStatsDTO;
import in.dicepay.reimbursement.dto.ExpenseClaimRequestDTO;
import in.dicepay.reimbursement.dto.ExpenseClaimResponseDTO;
import in.dicepay.reimbursement.dto.ExpenseClaimReviewDTO;
import in.dicepay.reimbursement.dto.ExpenseClaimSearchCriteria;
import in.dicepay.reimbursement.dto.ExpenseClaimSummaryDTO;
import in.dicepay.reimbursement.dto.ExpenseDashboardSummaryDTO;
import in.dicepay.reimbursement.dto.MonthlyExpenseTotalDTO;
import in.dicepay.reimbursement.dto.WeeklyClaimStatsDTO;
import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.enums.ExpenseCategory;
import in.dicepay.reimbursement.enums.UserRole;
import in.dicepay.reimbursement.model.ExpenseClaim;
import in.dicepay.reimbursement.model.User;
import in.dicepay.reimbursement.repository.ExpenseClaimRepository;
import in.dicepay.reimbursement.repository.UserRepository;
import in.dicepay.reimbursement.repository.spec.ExpenseClaimSpecifications;
import in.dicepay.reimbursement.mapper.ExpenseClaimMapper;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;

/**
 * Implementation of {@link ExpenseClaimService} containing all business logic
 * for expense-claim operations (both admin and employee).
 *
 * <ul>
 *   <li><b>Constructor injection</b> — all dependencies are final and injected
 *       via constructor, making the class immutable and test-friendly.</li>
 *   <li><b>Structured logging</b> — every operation logs entry/exit with
 *       relevant identifiers (claim ID, admin ID, employee ID) for traceability.</li>
 *   <li><b>Fail-fast validation</b> — business rules are checked early before
 *       any mutation, producing clear error messages.</li>
 *   <li><b>Transactional boundaries</b> — write operations are wrapped in
 *       {@code @Transactional} to ensure atomicity; reads use
 *       {@code readOnly = true} for performance.</li>
 *   <li><b>Entity validation before persist</b> — the service injects
 *       {@link jakarta.validation.Validator} and explicitly validates the
 *       entity against {@code @ValidExpenseClaim} before persist. Rules are
 *       defined declaratively via annotations; validation is triggered in
 *       the service layer for full control over error handling.</li>
 *   <li><b>File storage</b> — receipt attachments are stored on the local
 *       filesystem under a configurable directory, with the path reference
 *       persisted in the DB. File names are UUIDs to prevent collisions.</li>
 * </ul>
 */
@Slf4j
@Service
@SuppressWarnings("null")
public class ExpenseClaimServiceImpl implements ExpenseClaimService {

    /** Allowed MIME types for receipt uploads. */
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/png", "image/gif", "image/webp",
            "application/pdf"
    );

    /** Maximum receipt file size: 5 MB. */
    private static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024;

    private final ExpenseClaimRepository claimRepository;
    private final UserRepository userRepository;
    private final ExpenseClaimMapper claimMapper;
    private final Validator validator;
    private final Path receiptStorageDir;
    private final ClaimNotificationService notificationService;
    private final BigDecimal monthlyClaimLimit;

    public ExpenseClaimServiceImpl(ExpenseClaimRepository claimRepository,
                                   UserRepository userRepository,
                                   ExpenseClaimMapper claimMapper,
                                   Validator validator,
                                   AppProperties appProperties,
                                   ClaimNotificationService notificationService) {
        this.claimRepository = claimRepository;
        this.userRepository = userRepository;
        this.claimMapper = claimMapper;
        this.validator = validator;
        this.receiptStorageDir = Paths.get(appProperties.getReceipt().getStorageDir()).toAbsolutePath().normalize();
        this.notificationService = notificationService;
        this.monthlyClaimLimit = appProperties.getPolicy().getMonthlyClaimLimit();
    }

    // ==================================================================
    // Admin — Query operations
    // ==================================================================

    /** {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public DashboardStatsDTO getDashboardStats() {
        log.info("Fetching dashboard stats");

        List<Object[]> rows = claimRepository.getDashboardAggregates();
        Object[] row = (rows == null || rows.isEmpty() || rows.get(0) == null)
                ? new Object[]{0L, 0L, 0L, 0L, 0L, BigDecimal.ZERO}
                : rows.get(0);
        DashboardStatsDTO stats = claimMapper.toDashboardStatsDTO(row);

        log.info("Dashboard stats — total: {}, pending: {}, approved: {}, rejected: {}, requestForReopening: {}, totalAmount: {}",
                stats.getTotal(), stats.getPending(), stats.getApproved(),
                stats.getRejected(), stats.getRequestForReopening(), stats.getTotalAmount());

        return stats;
    }

    /** {@inheritDoc} 
    */
    @Override
    @Transactional(readOnly = true)
    public Page<ExpenseClaimResponseDTO> getAllClaims(ClaimStatus status, Pageable pageable) {
        log.info("Fetching claims — status filter: {}, page: {}, size: {}",
                status, pageable.getPageNumber(), pageable.getPageSize());

        Page<ExpenseClaim> claimsPage;
        if (status != null) {
            claimsPage = claimRepository.findByStatusWithRelations(status, pageable);
        } else {
            claimsPage = claimRepository.findAllWithRelations(pageable);
        }

        log.info("Retrieved {} claims (total: {})",
                claimsPage.getNumberOfElements(), claimsPage.getTotalElements());

        return claimsPage.map(claimMapper::toResponseDTO);
    }

    /** {@inheritDoc} 
    */
    @Override
    @Transactional(readOnly = true)
    public Page<ExpenseClaimResponseDTO> getAllClaims(ClaimStatus status, String search, Pageable pageable) {
        log.info("Fetching claims — status: {}, search: '{}', page: {}, size: {}",
                status, search, pageable.getPageNumber(), pageable.getPageSize());

        Page<ExpenseClaim> claimsPage;
        boolean hasSearch = search != null && !search.isBlank();

        if (hasSearch) {
            String searchPattern = "%" + sanitizeLikePattern(search) + "%";
            if (status != null) {
                claimsPage = claimRepository.searchClaimsByStatus(searchPattern, status, pageable);
            } else {
                claimsPage = claimRepository.searchClaims(searchPattern, pageable);
            }
        } else {
            if (status != null) {
                claimsPage = claimRepository.findByStatusWithRelations(status, pageable);
            } else {
                claimsPage = claimRepository.findAllWithRelations(pageable);
            }
        }

        log.info("Retrieved {} claims (total: {})",
                claimsPage.getNumberOfElements(), claimsPage.getTotalElements());

        return claimsPage.map(claimMapper::toResponseDTO);
    }

    /** {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public Page<ExpenseClaimResponseDTO> getAllClaimsFiltered(
            ClaimStatus status,
            ExpenseCategory expenseType,
            BigDecimal minAmount,
            BigDecimal maxAmount,
            LocalDate startDate,
            LocalDate endDate,
            String search,
            Pageable pageable) {

        log.info("Fetching claims (Specification) — status: {}, expenseType: {}, amount: [{}-{}], "
                        + "date: [{}-{}], search: '{}', page: {}, size: {}",
                status, expenseType, minAmount, maxAmount,
                startDate, endDate, search,
                pageable.getPageNumber(), pageable.getPageSize());

        // Sanitize the search term for LIKE patterns
        String sanitizedSearch = (search != null && !search.isBlank())
                ? sanitizeLikePattern(search)
                : null;

        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.fromAdminCriteria(
                status, expenseType, minAmount, maxAmount, startDate, endDate, sanitizedSearch);

        Page<ExpenseClaim> claimsPage = claimRepository.findAll(spec, pageable);

        log.info("Retrieved {} claims (total: {})",
                claimsPage.getNumberOfElements(), claimsPage.getTotalElements());

        return claimsPage.map(claimMapper::toResponseDTO);
    }

    /** {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public WeeklyClaimStatsDTO getWeeklyStats(int weekOffset) {
        if (weekOffset < 0 || weekOffset > 52) {
            throw new BadRequestException("weekOffset must be between 0 and 52");
        }

        log.info("Fetching weekly stats — weekOffset: {}", weekOffset);

        // Calculate the Monday 00:00 of the target week (ISO week: Mon=1 .. Sun=7)
        LocalDate today = LocalDate.now();
        LocalDate monday = today.with(DayOfWeek.MONDAY).minusWeeks(weekOffset);
        OffsetDateTime weekStart = monday.atStartOfDay().atOffset(ZoneOffset.UTC);
        OffsetDateTime weekEnd = weekStart.plusDays(7);

        List<Object[]> rows = claimRepository.countByDayOfWeek(weekStart, weekEnd);
        WeeklyClaimStatsDTO stats = claimMapper.toWeeklyStatsDTO(rows);

        long totalClaims = stats.getData().stream()
                .mapToLong(WeeklyClaimStatsDTO.DayCount::getClaims).sum();
        log.info("Weekly stats — weekOffset: {}, total claims: {}", weekOffset, totalClaims);

        return stats;
    }

    /** {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public ExpenseClaimResponseDTO getClaimById(UUID claimId) {
        log.info("Fetching claim by ID: {}", claimId);

        ExpenseClaim claim = findClaimOrThrow(claimId);
        return claimMapper.toResponseDTO(claim);
    }

    // ==================================================================
    // Admin — Command operations
    // ==================================================================

    /** {@inheritDoc}
     */
    @Override
    @Transactional
    public ExpenseClaimResponseDTO reviewClaim(UUID claimId,
                                               ExpenseClaimReviewDTO reviewDTO,
                                               UUID reviewerId) {
        log.info("Review request — claimId: {}, reviewerId: {}, targetStatus: {}",
                claimId, reviewerId, reviewDTO.getStatus());

        // 1. Validate the reviewer
        User admin = findAdminOrThrow(reviewerId);

        // 2. Fetch the claim
        ExpenseClaim claim = findClaimOrThrow(claimId);

        // 3. Assert the claim is not blocked
        if (claim.isBlocked()) {
            log.warn("Claim {} is blocked and cannot have its status changed", claimId);
            throw new ConflictException(
                    "This claim is blocked and its status cannot be changed.");
        }

        // 4. Assert the claim is reviewable (PENDING or REQUEST_FOR_REOPENING)
        assertClaimIsReviewable(claim);

        // 5. If rejecting a REQUEST_FOR_REOPENING claim, block it
        boolean shouldBlock = claim.getStatus() == ClaimStatus.REQUEST_FOR_REOPENING
                && reviewDTO.getStatus() == ClaimStatus.REJECTED;

        // 6. Apply the review
        claim.setStatus(reviewDTO.getStatus());
        claim.setReviewedBy(admin);
        claim.setReviewedAt(OffsetDateTime.now());
        claim.setAdminComment(reviewDTO.getAdminComment());
        if (shouldBlock) {
            claim.setBlocked(true);
        }

        // 7. Validate entity against business rules (mirrors DB CHECK constraints)
        validateEntityOrThrow(claim);

        // 6. Persist
        ExpenseClaim savedClaim = claimRepository.save(claim);

        log.info("Claim {} reviewed successfully — new status: {}, reviewer: {}",
                claimId, savedClaim.getStatus(), reviewerId);

        // 7. Send email notification to the employee (async — does not block response)
        notificationService.sendReviewNotification(savedClaim);

        return claimMapper.toResponseDTO(savedClaim);
    }

    // ==================================================================
    // Employee — Command operations
    // ==================================================================

    /** {@inheritDoc} 
    */
    @Override
    @Transactional
    public ExpenseClaimResponseDTO createClaim(ExpenseClaimRequestDTO requestDTO,
                                               MultipartFile receipt,
                                               UUID employeeId) {
        log.info("Create claim request — employeeId: {}, expenseType: {}, amount: {}",
                employeeId, requestDTO.getExpenseType(), requestDTO.getAmount());

        // 1. Validate the employee exists and is active
        User employee = findActiveUserOrThrow(employeeId);

        // 2. Enforce monthly claim limit policy
        enforceMonthlyClaimLimit(employeeId, requestDTO.getAmount());

        // 3. Reject duplicate claims
        rejectIfDuplicateClaim(employeeId, requestDTO);

        // 4. Validate receipt & pre-compute storage path (no disk I/O yet)
        String receiptRelativePath = null;
        if (receipt != null && !receipt.isEmpty()) {
            receiptRelativePath = validateAndPrepareReceiptPath(receipt, employeeId);
        }

        // 5. Build the entity from the DTO via the mapper (includes receipt path)
        ExpenseClaim claim = claimMapper.toEntity(requestDTO, employee, receiptRelativePath);

        // 6. Validate entity against business rules (mirrors DB CHECK constraints)
        validateEntityOrThrow(claim);

        // 7. Persist with flush — ensures DB path reference exists before file write.
        //    If this fails (constraint violation, etc.), no file is written to disk.
        ExpenseClaim savedClaim = claimRepository.saveAndFlush(claim);

        // 8. Store the actual file on disk only after DB persist succeeds.
        //    If this fails, the exception propagates and the transaction rolls back
        //    — no orphan DB record. If step 5 failed, we never reach here — no orphan file.
        if (receiptRelativePath != null) {
            writeReceiptToDisk(receipt, receiptRelativePath);
        }

        log.info("Claim {} created successfully for employee {}",
                savedClaim.getId(), employeeId);

        return claimMapper.toResponseDTO(savedClaim);
    }

    // ==================================================================
    // Employee — Query operations
    // ==================================================================

    /** {@inheritDoc} 
    */
    @Override
    @Transactional(readOnly = true)
        public Page<ExpenseClaimSummaryDTO> getMyClaimsPage(UUID employeeId,
                                ExpenseClaimSearchCriteria criteria,
                                Pageable pageable) {
        log.info("Fetching claims for employee {} — page: {}, size: {}",
            employeeId, pageable.getPageNumber(), pageable.getPageSize());

        ExpenseClaimSearchCriteria safeCriteria =
            criteria != null ? criteria : ExpenseClaimSearchCriteria.builder().build();

        Specification<ExpenseClaim> spec = Specification.where(
                ExpenseClaimSpecifications.belongsToUser(employeeId));

        spec = addIfNotNull(spec, ExpenseClaimSpecifications.search(safeCriteria.getSearch()));
        spec = addIfNotNull(spec, ExpenseClaimSpecifications.status(safeCriteria.getStatus()));
        spec = addIfNotNull(spec, ExpenseClaimSpecifications.expenseType(safeCriteria.getExpenseType()));
        spec = addIfNotNull(spec, ExpenseClaimSpecifications.amountRange(
                safeCriteria.getMinAmount(), safeCriteria.getMaxAmount()));
        spec = addIfNotNull(spec, ExpenseClaimSpecifications.expenseDateRange(
                safeCriteria.getStartDate(), safeCriteria.getEndDate()));

        Page<ExpenseClaimSummaryDTO> claimsPage =
            claimRepository.findMyClaimsSummary(spec, pageable)
                    .map(claimMapper::toSummaryDTO);

        log.info("Retrieved {} claims for employee {} (total: {})",
            claimsPage.getNumberOfElements(), employeeId, claimsPage.getTotalElements());

        return claimsPage;
    }

    /** {@inheritDoc} 
    */
    @Override
    @Transactional(readOnly = true)
    public ExpenseClaimResponseDTO getMyClaimById(UUID claimId, UUID employeeId) {
        log.info("Fetching claim {} for employee {}", claimId, employeeId);

        ExpenseClaim claim = claimRepository.findByIdAndUserIdWithRelations(claimId, employeeId)
                .orElseThrow(() -> {
                    log.warn("Claim {} not found for employee {}", claimId, employeeId);
                    return new ResourceNotFoundException("ExpenseClaim", claimId);
                });

        return claimMapper.toEmployeeResponseDTO(claim);
    }

    /** {@inheritDoc} 
    */
    @Override
    @Transactional(readOnly = true)
    public ExpenseDashboardSummaryDTO getMyDashboardSummary(UUID employeeId) {
        log.info("Fetching dashboard summary for employee {}", employeeId);

        List<ExpenseClaimRepository.StatusAggregate> statusAggregates =
                claimRepository.aggregateTotalsByStatus(employeeId);

        Map<ClaimStatus, ExpenseClaimRepository.StatusAggregate> byStatus = new EnumMap<>(ClaimStatus.class);
        if (statusAggregates != null) {
            for (ExpenseClaimRepository.StatusAggregate aggregate : statusAggregates) {
                if (aggregate != null && aggregate.getStatus() != null) {
                    byStatus.put(aggregate.getStatus(), aggregate);
                }
            }
        }

        BigDecimal pendingAmount = getAggregateAmount(byStatus.get(ClaimStatus.PENDING));
        BigDecimal approvedAmount = getAggregateAmount(byStatus.get(ClaimStatus.APPROVED));
        BigDecimal rejectedAmount = getAggregateAmount(byStatus.get(ClaimStatus.REJECTED));
        BigDecimal requestForReopeningAmount = getAggregateAmount(byStatus.get(ClaimStatus.REQUEST_FOR_REOPENING));

        long pendingCount = getAggregateCount(byStatus.get(ClaimStatus.PENDING));
        long approvedCount = getAggregateCount(byStatus.get(ClaimStatus.APPROVED));
        long rejectedCount = getAggregateCount(byStatus.get(ClaimStatus.REJECTED));
        long requestForReopeningCount = getAggregateCount(byStatus.get(ClaimStatus.REQUEST_FOR_REOPENING));

        BigDecimal totalAmount = pendingAmount.add(approvedAmount).add(rejectedAmount).add(requestForReopeningAmount);
        long totalCount = pendingCount + approvedCount + rejectedCount + requestForReopeningCount;

        List<ExpenseClaimRepository.MonthlyAggregate> monthlyAggregates =
                claimRepository.aggregateMonthlyTotals(employeeId);

        Map<YearMonth, BigDecimal> monthTotals = new HashMap<>();
        if (monthlyAggregates != null) {
            for (ExpenseClaimRepository.MonthlyAggregate aggregate : monthlyAggregates) {
                if (aggregate == null || aggregate.getYear() == null || aggregate.getMonth() == null) {
                    continue;
                }
                YearMonth key = YearMonth.of(aggregate.getYear(), aggregate.getMonth());
                monthTotals.put(key, aggregate.getTotalAmount() != null ? aggregate.getTotalAmount() : BigDecimal.ZERO);
            }
        }

        YearMonth end = YearMonth.now();
        YearMonth start = end.minusMonths(6);
        List<MonthlyExpenseTotalDTO> monthlyTotals = new ArrayList<>();

        for (int i = 0; i <= 6; i++) {
            YearMonth current = start.plusMonths(i);
            BigDecimal amount = monthTotals.getOrDefault(current, BigDecimal.ZERO);
            monthlyTotals.add(MonthlyExpenseTotalDTO.builder()
                    .month(current.toString())
                    .totalAmount(amount)
                    .build());
        }

        return ExpenseDashboardSummaryDTO.builder()
                .totalAmount(totalAmount)
                .pendingAmount(pendingAmount)
                .approvedAmount(approvedAmount)
                .rejectedAmount(rejectedAmount)
                .requestForReopeningAmount(requestForReopeningAmount)
                .totalCount(totalCount)
                .pendingCount(pendingCount)
                .approvedCount(approvedCount)
                .rejectedCount(rejectedCount)
                .requestForReopeningCount(requestForReopeningCount)
                .monthlyTotals(monthlyTotals)
                .build();
    }

    @Override
    @Transactional
    public ExpenseClaimResponseDTO updateClaimResponseDTO(UUID claimId,
                                                          ExpenseClaimRequestDTO requestDTO,
                                                          MultipartFile receipt,
                                                          UUID employeeId) {
        // Verify ownership and that claim exists
        ExpenseClaim claim = claimRepository.findByIdAndUserIdWithRelations(claimId, employeeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Claim not found or does not belong to this employee", claimId));

        // Only PENDING claims can be updated
        if (claim.getStatus() != ClaimStatus.PENDING) {
            throw new ConflictException(
                    "Only PENDING claims can be updated. Current status: " + claim.getStatus());
        }

        // Update claim fields
        claim.setTitle(requestDTO.getTitle());
        claim.setExpenseType(requestDTO.getExpenseType());
        claim.setAmount(requestDTO.getAmount());
        claim.setExpenseDate(requestDTO.getExpenseDate());
        claim.setDescription(requestDTO.getDescription());

        // Handle receipt update if provided
        if (receipt != null && !receipt.isEmpty()) {
            String receiptPath = validateAndPrepareReceiptPath(receipt, employeeId);
            claim.setReceiptPath(receiptPath);
        }

        // Validate the updated entity
        validateEntityOrThrow(claim);

        // Save to database
        claim = claimRepository.save(claim);
        log.info("Claim {} updated by employee {}", claimId, employeeId);

        // Persist receipt file after successful DB save
        if (receipt != null && !receipt.isEmpty()) {
            writeReceiptToDisk(receipt, claim.getReceiptPath());
        }

        return claimMapper.toResponseDTO(claim);
    }

    @Override
    @Transactional
    public void deleteClaim(UUID claimId, UUID employeeId) {
        // Verify ownership and that claim exists
        ExpenseClaim claim = claimRepository.findByIdAndUserIdWithRelations(claimId, employeeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Claim not found or does not belong to this employee", claimId));

        // Only PENDING claims can be deleted
        if (claim.getStatus() != ClaimStatus.PENDING) {
            throw new ConflictException(
                    "Only PENDING claims can be deleted. Current status: " + claim.getStatus());
        }

        // Clean up receipt file from disk before deleting from DB
        if (claim.getReceiptPath() != null && !claim.getReceiptPath().isEmpty()) {
            try {
                Path parentDir = receiptStorageDir.getParent();
                if (parentDir == null) {
                    log.warn("Receipt storage directory has no parent — cannot resolve receipt path");
                } else {
                    Path filePath = parentDir.resolve(claim.getReceiptPath()).normalize();
                    Files.deleteIfExists(filePath);
                    log.debug("Receipt file deleted from disk: {}", filePath);
                }
            } catch (IOException e) {
                log.warn("Failed to delete receipt file from disk: {}", e.getMessage());
            }
        }

        // Delete the claim from database
        claimRepository.delete(claim);
        log.info("Claim {} deleted by employee {}", claimId, employeeId);
    }

    /** {@inheritDoc} 
    */
    @Override
    @Transactional
    public ExpenseClaimResponseDTO requestReopenClaim(UUID claimId, UUID employeeId) {
        log.info("Request reopen — claimId: {}, employeeId: {}", claimId, employeeId);

        // Verify ownership
        ExpenseClaim claim = claimRepository.findByIdAndUserIdWithRelations(claimId, employeeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Claim not found or does not belong to this employee", claimId));

        // Only REJECTED claims can be reopened
        if (claim.getStatus() != ClaimStatus.REJECTED) {
            throw new ConflictException(
                    "Only REJECTED claims can be requested for reopening. Current status: "
                            + claim.getStatus());
        }

        // Blocked claims cannot be reopened
        if (claim.isBlocked()) {
            throw new ConflictException(
                    "This claim is blocked and cannot be reopened.");
        }

        // Change status — keep the existing reviewer and reviewedAt from the rejection
        claim.setStatus(ClaimStatus.REQUEST_FOR_REOPENING);

        // Validate and persist
        validateEntityOrThrow(claim);
        ExpenseClaim saved = claimRepository.save(claim);

        log.info("Claim {} status changed to REQUEST_FOR_REOPENING by employee {}",
                claimId, employeeId);

        return claimMapper.toResponseDTO(saved);
    }

    // ==================================================================
    // Private helper methods
    // ==================================================================

    /**
     * Rejects the claim if a duplicate already exists.
     *
     * <p>A claim is considered a duplicate when the same employee already has
     * an <b>active</b> claim (PENDING, APPROVED, or REQUEST_FOR_REOPENING)
     * with the same {@code expenseType}, {@code expenseDate}, and {@code amount}.
     * REJECTED claims are excluded — the employee may legitimately resubmit
     * a corrected version of a rejected expense.</p>
     *
     * @param employeeId the employee submitting the claim
     * @param requestDTO the incoming claim details
     * @throws ConflictException if an active duplicate claim already exists
     */
    private void rejectIfDuplicateClaim(UUID employeeId, ExpenseClaimRequestDTO requestDTO) {
        boolean duplicate = claimRepository.existsDuplicateClaim(
                employeeId,
                requestDTO.getExpenseType(),
                requestDTO.getExpenseDate(),
                requestDTO.getAmount());

        if (duplicate) {
            log.warn("Duplicate claim detected — employee: {}, expenseType: {}, expenseDate: {}, amount: {}",
                    employeeId, requestDTO.getExpenseType(), requestDTO.getExpenseDate(), requestDTO.getAmount());
            throw new ConflictException(
                    String.format("Duplicate claim detected. You already have an active claim "
                            + "for %s on %s with amount ₹%s. "
                            + "Please review your existing claims before submitting a new one.",
                            requestDTO.getExpenseType(),
                            requestDTO.getExpenseDate(),
                            requestDTO.getAmount().toPlainString()));
        }
    }

    /**
     * Enforces the monthly claim limit policy.
     *
     * <p>Calculates the total approved claim amount for the given employee
     * in the current calendar month. If the total already meets or exceeds
     * the configured limit ({@code app.policy.monthly-claim-limit}),
     * the new claim is rejected with a clear error message.</p>
     *
     * @param employeeId the employee submitting the claim
     * @param newClaimAmount the amount of the new claim being submitted
     * @throws BadRequestException if the monthly limit has been reached
     */
    private void enforceMonthlyClaimLimit(UUID employeeId, BigDecimal newClaimAmount) {
        YearMonth currentMonth = YearMonth.now();
        OffsetDateTime monthStart = currentMonth.atDay(1).atStartOfDay().atOffset(ZoneOffset.UTC);
        OffsetDateTime monthEnd = currentMonth.plusMonths(1).atDay(1).atStartOfDay().atOffset(ZoneOffset.UTC);

        BigDecimal approvedTotal = claimRepository.sumApprovedAmountByUserAndMonth(
                employeeId, monthStart, monthEnd);

        log.info("Monthly claim check — employee: {}, month: {}, approvedTotal: {}, limit: {}, newClaimAmount: {}",
                employeeId, currentMonth, approvedTotal, monthlyClaimLimit, newClaimAmount);

        if (approvedTotal.compareTo(monthlyClaimLimit) >= 0) {
            throw new BadRequestException(
                    String.format("Monthly reimbursement limit exceeded. "
                            + "Your approved claims for %s total ₹%s, "
                            + "which has already reached the monthly policy limit of ₹%s. "
                            + "No further claims can be submitted this month.",
                            currentMonth, approvedTotal.toPlainString(), monthlyClaimLimit.toPlainString()));
        }

        BigDecimal projectedTotal = approvedTotal.add(newClaimAmount);
        if (projectedTotal.compareTo(monthlyClaimLimit) > 0) {
            BigDecimal remainingAllowance = monthlyClaimLimit.subtract(approvedTotal);
            throw new BadRequestException(
                    String.format("Monthly reimbursement limit would be exceeded. "
                            + "Your approved claims for %s total ₹%s "
                            + "and the policy limit is ₹%s. "
                            + "You can only claim up to ₹%s more this month.",
                            currentMonth, approvedTotal.toPlainString(),
                            monthlyClaimLimit.toPlainString(), remainingAllowance.toPlainString()));
        }
    }

    /**
     * Escapes SQL LIKE special characters ({@code %}, {@code _}, {@code \}) in
     * user-supplied search input, then lower-cases and trims the result.
     */
    private String sanitizeLikePattern(String input) {
        return input.trim().toLowerCase()
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    /**
     * Retrieves a claim by ID or throws a {@link ResourceNotFoundException}.
     * Uses the eager-fetch query to avoid lazy-loading issues.
     */
    private ExpenseClaim findClaimOrThrow(UUID claimId) {
        return claimRepository.findByIdWithRelations(claimId)
                .orElseThrow(() -> {
                    log.warn("Claim not found: {}", claimId);
                    return new ResourceNotFoundException("ExpenseClaim", claimId);
                });
    }

    /**
     * Retrieves an active user by ID, verifies ADMIN role, or throws.
     */
    private User findAdminOrThrow(UUID reviewerId) {
        User user = findActiveUserOrThrow(reviewerId);

        if (user.getRole() != UserRole.ADMIN) {
            log.warn("User {} attempted to review a claim but is not an ADMIN (role: {})",
                    reviewerId, user.getRole());
            throw new ForbiddenActionException(
                    "Only users with ADMIN role can review expense claims");
        }

        return user;
    }

    /**
     * Retrieves a user by ID or throws.
     */
    private User findActiveUserOrThrow(UUID userId) {
        return userRepository.findById(Objects.requireNonNull(userId, "User ID must not be null"))
                .orElseThrow(() -> {
                    log.warn("User not found: {}", userId);
                    return new ResourceNotFoundException("User", userId);
                });
    }

    private void assertClaimIsReviewable(ExpenseClaim claim) {
        if (claim.getStatus() != ClaimStatus.PENDING
                && claim.getStatus() != ClaimStatus.REQUEST_FOR_REOPENING) {
            log.warn("Claim {} has already been reviewed (current status: {})",
                    claim.getId(), claim.getStatus());
            throw new ConflictException(
                    "Claim has already been reviewed with status: " + claim.getStatus()
                            + ". Only PENDING or REQUEST_FOR_REOPENING claims can be reviewed.");
        }
    }

    /**
     * Validates the entity using the {@link jakarta.validation.Validator} bean
     * against the {@link in.dicepay.reimbursement.validation.ValidExpenseClaim}
     * constraint.  Throws an {@link IllegalArgumentException} with a combined
     * error message if any violation is found.
     *
     * <p>Enterprise pattern: validation rules are defined declaratively via
     * annotations ({@code @ValidExpenseClaim} + {@code ExpenseClaimEntityValidator}),
     * but triggered explicitly in the service layer — keeping the entity a clean
     * persistence model while giving the service full control over when and how
     * validation errors are surfaced.</p>
     */
    private void validateEntityOrThrow(ExpenseClaim claim) {
        Set<ConstraintViolation<ExpenseClaim>> violations = validator.validate(claim);
        if (!violations.isEmpty()) {
            String errorMsg = violations.stream()
                    .map(ConstraintViolation::getMessage)
                    .reduce((a, b) -> a + "; " + b)
                    .orElse("Unknown validation error");
            log.error("Entity validation failed for claim {}: {}",
                    claim.getId() != null ? claim.getId() : "new", errorMsg);
            throw new IllegalArgumentException("Claim validation failed: " + errorMsg);
        }
    }

    /**
     * Validates the receipt file and pre-computes the storage path <b>without
     * performing any disk I/O</b>.  This allows the path to be persisted in
     * the database first; the actual file write happens only after a
     * successful DB flush — preventing orphan files when the transaction
     * fails.
     *
     * <p>Following security best practices:</p>
     * <ul>
     *   <li>File type is validated against an allow-list of MIME types</li>
     *   <li>File size is validated against a maximum threshold</li>
     *   <li>Original filename is discarded — a UUID-based name is generated
     *       to prevent path traversal and name collisions</li>
     *   <li>Files are organised by employee ID subdirectory</li>
     * </ul>
     *
     * @param file       the uploaded file
     * @param employeeId the owning employee's ID (used for subdirectory)
     * @return the relative path where the file <i>will be</i> stored
     * @throws FileValidationException if the file type or size is invalid
     */
    private String validateAndPrepareReceiptPath(MultipartFile file, UUID employeeId) {
        // Validate file size
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new FileValidationException(
                    "Receipt file size exceeds the maximum allowed size of 5 MB");
        }

        // Validate content type
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new FileValidationException(
                    "Invalid file type. Allowed types: JPEG, PNG, GIF, WebP, PDF");
        }

        // Determine file extension from content type
        String extension = switch (contentType.toLowerCase()) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/gif" -> ".gif";
            case "image/webp" -> ".webp";
            case "application/pdf" -> ".pdf";
            default -> "";
        };

        // Generate a UUID-based filename to prevent collisions and path traversal
        String safeFileName = UUID.randomUUID() + extension;

        // Build the relative path (relative to storage root) for DB storage
        String relativePath = receiptStorageDir.getFileName()
                + "/" + employeeId + "/" + safeFileName;

        log.info("Pre-computed receipt path: {}", relativePath);
        return relativePath;
    }

    /**
     * Writes the receipt file to disk at the previously computed relative
     * path.  This method is called <b>only after</b> the DB row (containing
     * the path reference) has been successfully flushed, ensuring no orphan
     * files are created when the transaction fails.
     *
     * @param file         the uploaded file
     * @param relativePath the pre-computed relative path (from
     *                     {@link #validateAndPrepareReceiptPath})
     * @throws FileStorageException if the file cannot be written to disk
     */
    private void writeReceiptToDisk(MultipartFile file, String relativePath) {
        Path parentDir = receiptStorageDir.getParent();
        if (parentDir == null) {
            throw new FileStorageException("Receipt storage directory has no parent — cannot store file");
        }
        Path targetPath = parentDir.resolve(relativePath).normalize();

        try {
            Files.createDirectories(targetPath.getParent());
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            log.error("Failed to store receipt file at {}: {}", relativePath, e.getMessage(), e);
            throw new FileStorageException("Failed to store receipt file. Please try again.");
        }

        log.info("Receipt stored at: {}", relativePath);
    }

    /*
     * Adds the {@code other} specification to the {@code base} specification
     * if {@code other} is not null.
     */
    private Specification<ExpenseClaim> addIfNotNull(Specification<ExpenseClaim> base,
                                                     Specification<ExpenseClaim> other) {
        return other == null ? base : base.and(other);
    }

    private BigDecimal getAggregateAmount(ExpenseClaimRepository.StatusAggregate aggregate) {
        return aggregate == null || aggregate.getTotalAmount() == null
                ? BigDecimal.ZERO
                : aggregate.getTotalAmount();
    }

    private long getAggregateCount(ExpenseClaimRepository.StatusAggregate aggregate) {
        if (aggregate == null) {
            return 0L;
        }

        Long count = aggregate.getCount();
        return count == null ? 0L : count;
    }

    // ==================================================================
    // Inner exception classes for file operations
    // ==================================================================

    /**
     * Thrown when a file fails validation checks (type, size).
     * Maps to HTTP 400 Bad Request.
     */
    public static class FileValidationException extends BusinessException {
        public FileValidationException(String message) {
            super(message, HttpStatus.BAD_REQUEST);
        }
    }

    /**
     * Thrown when a file cannot be persisted to disk.
     * Maps to HTTP 500 Internal Server Error.
     */
    public static class FileStorageException extends BusinessException {
        public FileStorageException(String message) {
            super(message, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}
