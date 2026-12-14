package in.dicepay.reimbursement.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Repository;

import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.enums.ExpenseCategory;
import in.dicepay.reimbursement.model.ExpenseClaim;

/**
 * Data-access layer for {@link ExpenseClaim} entities.
 * <p>Uses Spring Data JPA derived queries and {@code @Query} for any joins
 * that require eager-fetching to avoid N+1 problems.</p>
 */
@Repository
public interface ExpenseClaimRepository extends JpaRepository<ExpenseClaim, UUID>,
        JpaSpecificationExecutor<ExpenseClaim>,
        ExpenseClaimRepositoryCustom {

        interface StatusAggregate {
                ClaimStatus getStatus();

                BigDecimal getTotalAmount();

                Long getCount();
        }

        interface MonthlyAggregate {
                Integer getYear();

                Integer getMonth();

                BigDecimal getTotalAmount();
        }

    /**
     * Fetches a single claim with its associated {@code user} and {@code reviewedBy}
     * eagerly loaded in one SQL round-trip. Avoids the classic N+1 select issue
     * that occurs with {@link jakarta.persistence.FetchType#LAZY} associations.
     *
     * @param claimId the claim's primary key
     * @return the claim with relationships pre-loaded, or empty
     */
    @Query("SELECT c FROM ExpenseClaim c "
            + "LEFT JOIN FETCH c.user "
            + "LEFT JOIN FETCH c.reviewedBy "
            + "WHERE c.id = :claimId")
    Optional<ExpenseClaim> findByIdWithRelations(@Param("claimId") UUID claimId);

    /**
     * Paginated listing of all claims, eagerly fetching both the submitting
     * user and the reviewer in a single query.
     *
     * <p>A separate count query is provided because {@code FETCH JOIN} and
     * pagination do not mix well in a single JPQL statement — Hibernate
     * would otherwise fall back to in-memory pagination with a warning.</p>
     *
     * @param pageable pagination and sorting parameters
     * @return a page of claims with relationships pre-loaded
     */
    @Query(value = "SELECT c FROM ExpenseClaim c "
            + "LEFT JOIN FETCH c.user "
            + "LEFT JOIN FETCH c.reviewedBy",
            countQuery = "SELECT COUNT(c) FROM ExpenseClaim c")
    Page<ExpenseClaim> findAllWithRelations(Pageable pageable);

    /**
     * Paginated listing of claims filtered by status, with eager fetching.
     *
     * @param status   the claim status to filter by
     * @param pageable pagination and sorting parameters
     * @return a page of matching claims
     */
    @Query(value = "SELECT c FROM ExpenseClaim c "
            + "LEFT JOIN FETCH c.user "
            + "LEFT JOIN FETCH c.reviewedBy "
            + "WHERE c.status = :status",
            countQuery = "SELECT COUNT(c) FROM ExpenseClaim c WHERE c.status = :status")
    Page<ExpenseClaim> findByStatusWithRelations(@Param("status") ClaimStatus status,
                                                 Pageable pageable);

    /**
     * Paginated listing of claims submitted by a specific user.
     *
     * @param userId   the submitting user's ID
     * @param pageable pagination and sorting parameters
     * @return a page of the user's claims
     */
    @Query(value = "SELECT c FROM ExpenseClaim c "
            + "LEFT JOIN FETCH c.user "
            + "LEFT JOIN FETCH c.reviewedBy "
            + "WHERE c.user.id = :userId",
            countQuery = "SELECT COUNT(c) FROM ExpenseClaim c WHERE c.user.id = :userId")
    Page<ExpenseClaim> findByUserIdWithRelations(@Param("userId") UUID userId,
                                                 Pageable pageable);

    /**
     * Paginated listing of claims submitted by a specific user, filtered by status.
     * Eagerly loads both user and reviewer to avoid N+1 selects.
     *
     * @param userId   the submitting user's ID
     * @param status   the claim status to filter by
     * @param pageable pagination and sorting parameters
     * @return a page of the user's claims matching the given status
     */
    @Query(value = "SELECT c FROM ExpenseClaim c "
            + "LEFT JOIN FETCH c.user "
            + "LEFT JOIN FETCH c.reviewedBy "
            + "WHERE c.user.id = :userId AND c.status = :status",
            countQuery = "SELECT COUNT(c) FROM ExpenseClaim c "
                    + "WHERE c.user.id = :userId AND c.status = :status")
    Page<ExpenseClaim> findByUserIdAndStatusWithRelations(@Param("userId") UUID userId,
                                                          @Param("status") ClaimStatus status,
                                                          Pageable pageable);

    /**
     * Fetches a single claim by ID scoped to a specific user.
     * Prevents one user from viewing another user's claim detail.
     *
     * @param claimId the claim's primary key
     * @param userId  the owning user's ID
     * @return the claim with relationships pre-loaded, or empty
     */
    @Query("SELECT c FROM ExpenseClaim c "
            + "LEFT JOIN FETCH c.user "
            + "LEFT JOIN FETCH c.reviewedBy "
            + "WHERE c.id = :claimId AND c.user.id = :userId")
    Optional<ExpenseClaim> findByIdAndUserIdWithRelations(@Param("claimId") UUID claimId,
                                                          @Param("userId") UUID userId);

    // ==================================================================
    // Dashboard aggregate stats — single query for all counts + sum
    // ==================================================================

    /**
     * Fetches all dashboard statistics in a single database round-trip:
     * total count, per-status counts, and sum of all claim amounts.
     *
     * <p>Returns an {@code Object[]} with indices:</p>
     * <ol start="0">
     *   <li>{@code COUNT(*)} — total claims</li>
     *   <li>{@code SUM(CASE PENDING)} — pending count</li>
     *   <li>{@code SUM(CASE APPROVED)} — approved count</li>
     *   <li>{@code SUM(CASE REJECTED)} — rejected count</li>
     *   <li>{@code SUM(CASE REQUEST_FOR_REOPENING)} — reopen-requested count</li>
     *   <li>{@code COALESCE(SUM(amount), 0)} — total amount</li>
     * </ol>
     *
     * @return a single-element list containing the aggregate row
     */
    @Query("SELECT COUNT(c), "
            + "SUM(CASE WHEN c.status = 'PENDING' THEN 1 ELSE 0 END), "
            + "SUM(CASE WHEN c.status = 'APPROVED' THEN 1 ELSE 0 END), "
            + "SUM(CASE WHEN c.status = 'REJECTED' THEN 1 ELSE 0 END), "
            + "SUM(CASE WHEN c.status = 'REQUEST_FOR_REOPENING' THEN 1 ELSE 0 END), "
            + "COALESCE(SUM(c.amount), 0) "
            + "FROM ExpenseClaim c")
    List<Object[]> getDashboardAggregates();

    // ==================================================================
    // Weekly stats — GROUP BY projection (avoids loading full entities)
    // ==================================================================

    /**
     * Returns claim counts grouped by ISO day-of-week for the given date range.
     * Each row is an {@code Object[]} of {@code [dayOfWeek (int 1–7), count (long)]}.
     *
     * <p>Uses PostgreSQL's {@code EXTRACT(ISODOW FROM ...)} which returns
     * Monday = 1 … Sunday = 7 (ISO 8601 convention).</p>
     *
     * <p>This is a <strong>native query</strong> because {@code ISODOW} is not
     * part of the JPQL/HQL standard {@code EXTRACT} fields.</p>
     *
     * @param start inclusive start of the date range
     * @param end   exclusive end of the date range
     * @return list of [dayOfWeek, count] tuples
     */
    @Query(value = "SELECT EXTRACT(ISODOW FROM ec.created_at) AS dow, COUNT(*) AS cnt "
            + "FROM expense_claims ec "
            + "WHERE ec.created_at >= :start AND ec.created_at < :end "
            + "GROUP BY EXTRACT(ISODOW FROM ec.created_at)",
            nativeQuery = true)
    List<Object[]> countByDayOfWeek(@Param("start") OffsetDateTime start,
                                    @Param("end") OffsetDateTime end);

    // ==================================================================
    // Text search — search across user name, expense type, description
    // ==================================================================

    /**
     * Paginated search across claim fields: user name, expense type (as string),
     * and description. Case-insensitive substring matching.
     *
     * @param search   the search term (already lowercased by caller)
     * @param pageable pagination and sorting parameters
     * @return a page of matching claims
     */
    @Query(value = "SELECT c FROM ExpenseClaim c "
            + "LEFT JOIN FETCH c.user "
            + "LEFT JOIN FETCH c.reviewedBy "
            + "WHERE LOWER(c.user.name) LIKE :search ESCAPE '\\' "
            + "OR LOWER(c.title) LIKE :search ESCAPE '\\' "
            + "OR LOWER(CAST(c.expenseType AS java.lang.String)) LIKE :search ESCAPE '\\' "
            + "OR LOWER(c.description) LIKE :search ESCAPE '\\'",
            countQuery = "SELECT COUNT(c) FROM ExpenseClaim c "
                    + "WHERE LOWER(c.user.name) LIKE :search ESCAPE '\\' "
                    + "OR LOWER(c.title) LIKE :search ESCAPE '\\' "
                    + "OR LOWER(CAST(c.expenseType AS java.lang.String)) LIKE :search ESCAPE '\\' "
                    + "OR LOWER(c.description) LIKE :search ESCAPE '\\'")
    Page<ExpenseClaim> searchClaims(@Param("search") String search,
                                    Pageable pageable);

    /**
     * Paginated search combined with status filter.
     *
     * @param search   the search term (already lowercased by caller)
     * @param status   the claim status to filter by
     * @param pageable pagination and sorting parameters
     * @return a page of matching claims
     */
    @Query(value = "SELECT c FROM ExpenseClaim c "
            + "LEFT JOIN FETCH c.user "
            + "LEFT JOIN FETCH c.reviewedBy "
            + "WHERE c.status = :status "
            + "AND (LOWER(c.user.name) LIKE :search ESCAPE '\\' "
            + "OR LOWER(c.title) LIKE :search ESCAPE '\\' "
            + "OR LOWER(CAST(c.expenseType AS java.lang.String)) LIKE :search ESCAPE '\\' "
            + "OR LOWER(c.description) LIKE :search ESCAPE '\\')",
            countQuery = "SELECT COUNT(c) FROM ExpenseClaim c "
                    + "WHERE c.status = :status "
                    + "AND (LOWER(c.user.name) LIKE :search ESCAPE '\\' "
                    + "OR LOWER(c.title) LIKE :search ESCAPE '\\' "
                    + "OR LOWER(CAST(c.expenseType AS java.lang.String)) LIKE :search ESCAPE '\\' "
                    + "OR LOWER(c.description) LIKE :search ESCAPE '\\')")
    Page<ExpenseClaim> searchClaimsByStatus(@Param("search") String search,
                                            @Param("status") ClaimStatus status,
                                            Pageable pageable);

    // ==================================================================
    // Employee dashboard — aggregate queries
    // ==================================================================

    /**
     * Aggregates claim totals by status for a given employee.
     * Returns a list of rows with {@code [status, totalAmount, count]}.
      *
      * @param userId the employee's UUID
      * @return list of [status, totalAmount, count] tuples
     */
    @Query("SELECT c.status as status, SUM(c.amount) as totalAmount, COUNT(c) as count "
            + "FROM ExpenseClaim c WHERE c.user.id = :userId GROUP BY c.status")
    List<StatusAggregate> aggregateTotalsByStatus(@Param("userId") UUID userId);

    /**
     * Aggregates monthly totals for a given employee.
     */
    @Query("SELECT YEAR(c.expenseDate) as year, MONTH(c.expenseDate) as month, SUM(c.amount) as totalAmount "
            + "FROM ExpenseClaim c WHERE c.user.id = :userId "
            + "GROUP BY YEAR(c.expenseDate), MONTH(c.expenseDate) "
            + "ORDER BY YEAR(c.expenseDate), MONTH(c.expenseDate)")
    List<MonthlyAggregate> aggregateMonthlyTotals(@Param("userId") UUID userId);

    /**
     * Checks whether an active (non-REJECTED) duplicate claim already exists
     * for the given employee with the same expense type, expense date, and amount.
     *
     * <p>A claim is considered a duplicate when all three business fields match:
     * {@code expenseType}, {@code expenseDate}, and {@code amount}. Only active
     * claims (PENDING, APPROVED, REQUEST_FOR_REOPENING) are considered — REJECTED
     * claims are excluded so the employee can legitimately resubmit.</p>
     *
     * @param userId      the employee's UUID
     * @param expenseType the expense category
     * @param expenseDate the date of the expense
     * @param amount      the claim amount
     * @return {@code true} if a matching active claim already exists
     */
    @Query("SELECT CASE WHEN COUNT(c) > 0 THEN true ELSE false END "
            + "FROM ExpenseClaim c "
            + "WHERE c.user.id = :userId "
            + "AND c.expenseType = :expenseType "
            + "AND c.expenseDate = :expenseDate "
            + "AND c.amount = :amount "
            + "AND c.status <> 'REJECTED'")
    boolean existsDuplicateClaim(@Param("userId") UUID userId,
                                 @Param("expenseType") ExpenseCategory expenseType,
                                 @Param("expenseDate") LocalDate expenseDate,
                                 @Param("amount") BigDecimal amount);

    /**
     * Sums the total amount of approved claims for a given employee
     * whose {@code createdAt} falls within the specified date range.
     * Used to enforce the per-employee monthly claim limit policy.
     *
     * @param userId the employee's UUID
     * @param start  inclusive start of the date range (first instant of the month)
     * @param end    exclusive end of the date range (first instant of the next month)
     * @return the sum of approved claim amounts, or {@code null} if none exist
     */
    @Query("SELECT COALESCE(SUM(c.amount), 0) FROM ExpenseClaim c "
            + "WHERE c.user.id = :userId "
            + "AND c.status = 'APPROVED' "
            + "AND c.createdAt >= :start "
            + "AND c.createdAt < :end")
    BigDecimal sumApprovedAmountByUserAndMonth(@Param("userId") UUID userId,
                                               @Param("start") OffsetDateTime start,
                                               @Param("end") OffsetDateTime end);

    @Override
    @NonNull
    <S extends ExpenseClaim> S saveAndFlush(@NonNull S entity);
}
