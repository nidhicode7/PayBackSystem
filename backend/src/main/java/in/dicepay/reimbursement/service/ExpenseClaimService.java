package in.dicepay.reimbursement.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import in.dicepay.reimbursement.dto.DashboardStatsDTO;
import in.dicepay.reimbursement.dto.ExpenseClaimRequestDTO;
import in.dicepay.reimbursement.dto.ExpenseClaimResponseDTO;
import in.dicepay.reimbursement.dto.ExpenseClaimReviewDTO;
import in.dicepay.reimbursement.dto.ExpenseClaimSearchCriteria;
import in.dicepay.reimbursement.dto.ExpenseClaimSummaryDTO;
import in.dicepay.reimbursement.dto.ExpenseDashboardSummaryDTO;
import in.dicepay.reimbursement.dto.WeeklyClaimStatsDTO;
import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.enums.ExpenseCategory;
/**
 * Service contract for expense-claim operations.
 */
public interface ExpenseClaimService {

    // ==================================================================
    // Admin operations
    // ==================================================================

    /**
     * Lists all expense claims with optional status filtering and pagination.
     *
     * @param status   optional filter — if {@code null}, returns all claims
     * @param pageable pagination and sorting parameters
     * @return a page of claim response DTOs
     */
    /**
     * Returns aggregate dashboard statistics: total, pending, approved,
     * rejected counts and total claim amount.
     *
     * @return a DTO with all summary stats
     */
    DashboardStatsDTO getDashboardStats();

    /**
     * @param status
     * @param pageable
     * @return
     */
    Page<ExpenseClaimResponseDTO> getAllClaims(ClaimStatus status, Pageable pageable);

    /**
     * Lists all expense claims with optional status filtering, text search, and pagination.
     *
     * @param status   optional filter — if {@code null}, returns all claims
     * @param search   optional text search — searches across user name, expense type, description
     * @param pageable pagination and sorting parameters
     * @return a page of claim response DTOs
     */
    Page<ExpenseClaimResponseDTO> getAllClaims(ClaimStatus status, String search, Pageable pageable);

    /**
     * Lists all expense claims with advanced filtering using JPA Specifications.
     * Supports filtering by status, expense category, amount range, date range,
     * and text search — all combined dynamically at query time.
     *
     * @param status      optional status filter
     * @param expenseType optional expense category filter
     * @param minAmount   optional minimum amount filter
     * @param maxAmount   optional maximum amount filter
     * @param startDate   optional expense date range start (inclusive)
     * @param endDate     optional expense date range end (inclusive)
     * @param search      optional text search across employee name, title, description
     * @param pageable    pagination and sorting parameters
     * @return a page of claim response DTOs
     */
    Page<ExpenseClaimResponseDTO> getAllClaimsFiltered(
            ClaimStatus status,
            ExpenseCategory expenseType,
            BigDecimal minAmount,
            BigDecimal maxAmount,
            LocalDate startDate,
            LocalDate endDate,
            String search,
            Pageable pageable);

    /**
     * Returns claim counts bucketed by day of the week (Mon–Sun) for the
     * given week offset. 0 = current week, 1 = last week, etc.
     *
     * @param weekOffset how many weeks back from the current week (0-based)
     * @return a DTO containing day-by-day claim counts
     */
    WeeklyClaimStatsDTO getWeeklyStats(int weekOffset);

    /**
     * Retrieves a single expense claim by its ID.
     *
     * @param claimId the claim's UUID
     * @return the claim response DTO
     * @throws in.dicepay.reimbursement.common.ResourceNotFoundException if not found
     */
    ExpenseClaimResponseDTO getClaimById(UUID claimId);

    /**
     * Reviews (approves or rejects) an expense claim.
     *
     * <p>Business rules enforced:</p>
     * <ul>
     *   <li>Only PENDING or REQUEST_FOR_REOPENING claims can be reviewed</li>
     *   <li>The reviewer must exist and must have the ADMIN role</li>
     *   <li>Admin can only set status to APPROVED or REJECTED</li>
     * </ul>
     *
     * @param claimId    the claim to review (from path variable)
     * @param reviewDTO  the review decision and optional comment
     * @param reviewerId the UUID of the admin performing the review
     * @return the updated claim response DTO
     * @throws in.dicepay.reimbursement.common.ResourceNotFoundException if claim or admin not found
     * @throws in.dicepay.reimbursement.common.ConflictException         if claim is already reviewed
     * @throws in.dicepay.reimbursement.common.ForbiddenActionException  if reviewer is not an admin
     */
    ExpenseClaimResponseDTO reviewClaim(UUID claimId, ExpenseClaimReviewDTO reviewDTO, UUID reviewerId);

    // ==================================================================
    // Employee operations
    // ==================================================================

    /**
     * Creates a new expense claim for the given employee.
     *
     * <p>Business rules enforced:</p>
     * <ul>
     *   <li>The submitter must exist and be an active (non-deleted) user</li>
     *   <li>Amount must be positive (validated at DTO and entity level)</li>
     *   <li>Expense date cannot be in the future</li>
     *   <li>All required fields must be non-empty</li>
     *   <li>Claim always starts in PENDING status</li>
     * </ul>
     *
     * @param requestDTO the claim details
     * @param receipt    optional receipt file to store on disk
     * @param employeeId the UUID of the employee submitting the claim
     * @return the created claim response DTO
     * @throws in.dicepay.reimbursement.common.ResourceNotFoundException if the employee is not found
     */
    ExpenseClaimResponseDTO createClaim(ExpenseClaimRequestDTO requestDTO,
                                        MultipartFile receipt,
                                        UUID employeeId);

    /**
     * Lists claims submitted by the given employee using dynamic query criteria.
     *
     * @param employeeId the employee's UUID
     * @param criteria   search and filter parameters
     * @param pageable   pagination and sorting parameters
     * @return a page of lightweight claim summary DTOs
     */
    Page<ExpenseClaimSummaryDTO> getMyClaimsPage(UUID employeeId,
                                                 ExpenseClaimSearchCriteria criteria,
                                                 Pageable pageable);

    /**
     * Retrieves a single claim owned by the given employee.
     *
     * <p>Ensures ownership — an employee cannot view another employee's claim.
     * Admin comments are only included if the claim has been reviewed.</p>
     *
     * @param claimId    the claim's UUID
     * @param employeeId the owning employee's UUID
     * @return the claim response DTO
     * @throws in.dicepay.reimbursement.common.ResourceNotFoundException if claim not found
     *         or does not belong to this employee
     */
    ExpenseClaimResponseDTO getMyClaimById(UUID claimId, UUID employeeId);

    /**
     * Returns dashboard summary metrics for the authenticated employee.
     *
     * @param employeeId employee identifier
     * @return dashboard summary
     */
    ExpenseDashboardSummaryDTO getMyDashboardSummary(UUID employeeId);

    /**
     * Updates an existing expense claim owned by the given employee.
     *
     * <p>Business rules enforced:</p>
     * <ul>
     *   <li>Only the claim owner can update it</li>
     *   <li>Only PENDING claims can be updated</li>
     *   <li>Updated amount must be positive</li>
     *   <li>Expense date cannot be in the future</li>
     * </ul>
     *
     * @param claimId    the claim's UUID
     * @param requestDTO the updated claim details
     * @param receipt    optional new receipt file to replace the old one
     * @param employeeId the owning employee's UUID
     * @return the updated claim response DTO
     * @throws in.dicepay.reimbursement.common.ResourceNotFoundException if claim not found
     *         or does not belong to this employee
     * @throws in.dicepay.reimbursement.common.ConflictException if claim has already been reviewed
     */
    ExpenseClaimResponseDTO updateClaimResponseDTO(UUID claimId,
                                                   ExpenseClaimRequestDTO requestDTO,
                                                   MultipartFile receipt,
                                                   UUID employeeId);

    /**
     * Deletes an expense claim owned by the given employee.
     *
     * <p>Business rules enforced:</p>
     * <ul>
     *   <li>Only the claim owner can delete it</li>
     *   <li>Only PENDING claims can be deleted</li>
     * </ul>
     *
     * @param claimId    the claim's UUID
     * @param employeeId the owning employee's UUID
     * @throws in.dicepay.reimbursement.common.ResourceNotFoundException if claim not found
     *         or does not belong to this employee
     * @throws in.dicepay.reimbursement.common.ConflictException if claim is not PENDING
     */
    void deleteClaim(UUID claimId, UUID employeeId);

    /**
     * Requests reopening of a REJECTED expense claim.
     *
     * <p>Business rules enforced:</p>
     * <ul>
     *   <li>Only the claim owner can request reopening</li>
     *   <li>Only REJECTED claims can be reopened — the claim must have been
     *       reviewed by an admin first</li>
     *   <li>Sets status to REQUEST_FOR_REOPENING, preserving the existing
     *       reviewer and reviewedAt from the rejection</li>
     * </ul>
     *
     * @param claimId    the claim's UUID
     * @param employeeId the owning employee's UUID
     * @return the updated claim response DTO with status REQUEST_FOR_REOPENING
     * @throws in.dicepay.reimbursement.common.ResourceNotFoundException if claim not found
     *         or does not belong to this employee
     * @throws in.dicepay.reimbursement.common.ConflictException if claim is not REJECTED
     */
    ExpenseClaimResponseDTO requestReopenClaim(UUID claimId, UUID employeeId);
}
