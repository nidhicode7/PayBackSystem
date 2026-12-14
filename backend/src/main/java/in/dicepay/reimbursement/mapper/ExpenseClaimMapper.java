package in.dicepay.reimbursement.mapper;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import in.dicepay.reimbursement.dto.DashboardStatsDTO;
import in.dicepay.reimbursement.dto.ExpenseClaimRequestDTO;
import in.dicepay.reimbursement.dto.ExpenseClaimResponseDTO;
import in.dicepay.reimbursement.dto.ExpenseClaimSummaryDTO;
import in.dicepay.reimbursement.dto.WeeklyClaimStatsDTO;
import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.model.ExpenseClaim;
import in.dicepay.reimbursement.model.ExpenseClaimSummary;
import in.dicepay.reimbursement.model.User;

/**
 * Maps between {@link ExpenseClaim} entity and Expense Claim DTOs.
 */
@Component
public class ExpenseClaimMapper {

    private static final Logger log = LoggerFactory.getLogger(ExpenseClaimMapper.class);

    /**
     * Converts an {@link ExpenseClaimRequestDTO} to an {@link ExpenseClaim} entity.
     *
     * <p>The receipt path is accepted as a separate parameter because it is
     * derived from the uploaded {@code MultipartFile} (not from the JSON
     * request body), so it does not belong on the request DTO.</p>
     *
     * @param dto         the incoming request DTO
     * @param user        the user submitting the expense claim
     * @param receiptPath the pre-computed receipt storage path, or {@code null}
     * @return a new ExpenseClaim entity in PENDING status
     */
    public ExpenseClaim toEntity(ExpenseClaimRequestDTO dto, User user, String receiptPath) {
        log.debug("Mapping ExpenseClaimRequestDTO to entity — userId: {}, expenseType: {}, amount: {}",
                user != null ? user.getId() : "null", dto.getExpenseType(), dto.getAmount());
        return ExpenseClaim.builder()
                .user(user)
                .title(dto.getTitle())
                .expenseType(dto.getExpenseType())
                .amount(dto.getAmount())
                .description(dto.getDescription())
                .expenseDate(dto.getExpenseDate())
                .receiptPath(receiptPath)
                .status(ClaimStatus.PENDING)
                .build();
    }

    /**
     * Converts an {@link ExpenseClaim} entity to an {@link ExpenseClaimResponseDTO}.
     *
     * @param claim the expense claim entity (with user and reviewedBy eagerly available)
     * @return the response DTO
     */
    public ExpenseClaimResponseDTO toResponseDTO(ExpenseClaim claim) {
        log.debug("Mapping ExpenseClaim entity to ResponseDTO — claimId: {}, status: {}",
                claim.getId(), claim.getStatus());
        User user = claim.getUser();

        ExpenseClaimResponseDTO.ExpenseClaimResponseDTOBuilder builder = ExpenseClaimResponseDTO.builder()
                .id(claim.getId())
                .userId(user != null ? user.getId() : null)
                .userName(user != null ? user.getName() : null)
                .title(claim.getTitle())
                .expenseType(claim.getExpenseType())
                .amount(claim.getAmount())
                .description(claim.getDescription())
                .expenseDate(claim.getExpenseDate())
                .receiptUrl(toReceiptUrl(claim.getReceiptPath()))
                .status(claim.getStatus())
                .createdAt(claim.getCreatedAt())
                .updatedAt(claim.getUpdatedAt())
                .adminComment(claim.getAdminComment());

        User reviewedBy = claim.getReviewedBy();
        if (reviewedBy != null) {
            builder.reviewedBy(reviewedBy.getId())
                    .reviewedByName(reviewedBy.getName());
        }

        builder.reviewedAt(claim.getReviewedAt());
        builder.blocked(claim.isBlocked());

        return builder.build();
    }

    /**
     * Converts an {@link ExpenseClaim} entity to an {@link ExpenseClaimResponseDTO}
     * tailored for the <b>employee</b> view.
     *
     * <p>Differences from the admin {@link #toResponseDTO(ExpenseClaim)}:</p>
     * <ul>
     *   <li>{@code reviewedBy} / {@code reviewedByName} are <b>always omitted</b>
     *       — employees do not need to know which admin reviewed their claim.</li>
     *   <li>{@code adminComment} is included <b>only</b> when the claim has been
     *       reviewed (i.e. status is not PENDING), matching the interface-level
     *       contract documented on
     *       {@link in.dicepay.reimbursement.service.ExpenseClaimService#getMyClaimById}.</li>
     * </ul>
     *
     * @param claim the expense claim entity (with user eagerly available)
     * @return the employee-scoped response DTO
     */
    public ExpenseClaimResponseDTO toEmployeeResponseDTO(ExpenseClaim claim) {
        log.debug("Mapping ExpenseClaim entity to employee ResponseDTO — claimId: {}, status: {}",
                claim.getId(), claim.getStatus());
        User user = claim.getUser();

        ExpenseClaimResponseDTO.ExpenseClaimResponseDTOBuilder builder = ExpenseClaimResponseDTO.builder()
                .id(claim.getId())
                .userId(user != null ? user.getId() : null)
                .userName(user != null ? user.getName() : null)
                .title(claim.getTitle())
                .expenseType(claim.getExpenseType())
                .amount(claim.getAmount())
                .description(claim.getDescription())
                .expenseDate(claim.getExpenseDate())
                .receiptUrl(toReceiptUrl(claim.getReceiptPath()))
                .status(claim.getStatus())
                .createdAt(claim.getCreatedAt())
                .updatedAt(claim.getUpdatedAt())
                .reviewedAt(claim.getReviewedAt())
                .blocked(claim.isBlocked());

        // Admin comment is only visible to employees once the claim has been reviewed
        if (claim.getStatus() != null && claim.getStatus() != ClaimStatus.PENDING) {
            builder.adminComment(claim.getAdminComment());
        }

        return builder.build();
    }

    /**
     * Converts an {@link ExpenseClaimSummary} model (from repository) to
     * {@link ExpenseClaimSummaryDTO} (for API response).
     *
     * <p>This follows the proper layering: Repository → Model → Service → DTO → Controller</p>
     *
     * @param summary the summary model from repository
     * @return the summary DTO for API response
     */
    public ExpenseClaimSummaryDTO toSummaryDTO(ExpenseClaimSummary summary) {
        log.debug("Mapping ExpenseClaimSummary to SummaryDTO — claimId: {}", summary.getId());
        return ExpenseClaimSummaryDTO.builder()
                .id(summary.getId())
                .title(summary.getTitle())
                .expenseType(summary.getExpenseType())
                .amount(summary.getAmount())
                .expenseDate(summary.getExpenseDate())
                .status(summary.getStatus())
                .createdAt(summary.getCreatedAt())
                .summary(summary.getSummary())
                .build();
    }
    // ==================================================================
    // Helper — receipt path → API URL
    // ==================================================================

    /**
     * Converts a stored receipt path (e.g. {@code receipts/<userId>/<file>.jpg})
     * to an API-relative URL (e.g. {@code /receipts/<userId>/<file>.jpg}).
     *
     * <p>The receipt storage writes paths like
     * {@code receipts/<employeeId>/<uuid>.ext}. The first segment ({@code receipts})
     * matches the controller mapping, so we simply prepend {@code /}.</p>
     *
     * @param receiptPath the raw path stored in the database, or {@code null}
     * @return the API-relative URL, or {@code null} if no receipt exists
     */
    private String toReceiptUrl(String receiptPath) {
        if (receiptPath == null || receiptPath.isBlank()) {
            return null;
        }
        // Path is stored as "receipts/<userId>/<file>" — prepend "/" to make it API-relative
        return receiptPath.startsWith("/") ? receiptPath : "/" + receiptPath;
    }

    // ==================================================================
    // Dashboard & weekly stats mappers
    // ==================================================================

    /**
     * Maps a raw aggregate row from
     * {@link in.dicepay.reimbursement.repository.ExpenseClaimRepository#getDashboardAggregates()}
     * to a {@link DashboardStatsDTO}.
     *
     * <p>Expected array layout: [total, pending, approved, rejected, requestForReopening, totalAmount].</p>
     *
     * @param row the database aggregate row
     * @return the populated dashboard stats DTO
     */
    public DashboardStatsDTO toDashboardStatsDTO(Object[] row) {
        log.debug("Mapping dashboard aggregate row to DashboardStatsDTO");
        return DashboardStatsDTO.builder()
                .total(toLong(row[0]))
                .pending(toLong(row[1]))
                .approved(toLong(row[2]))
                .rejected(toLong(row[3]))
                .requestForReopening(toLong(row[4]))
                .totalAmount(row[5] instanceof BigDecimal bd ? bd
                        : row[5] != null ? new BigDecimal(row[5].toString())
                        : BigDecimal.ZERO)
                .build();
    }

    /** Null-safe conversion of a DB aggregate value to {@code long}. */
    private long toLong(Object value) {
        return value instanceof Number n ? n.longValue() : 0L;
    }

    /**
     * Maps day-of-week count rows from
     * {@link in.dicepay.reimbursement.repository.ExpenseClaimRepository#countByDayOfWeek}
     * to a {@link WeeklyClaimStatsDTO}.
     *
     * <p>Each input row is {@code [dayOfWeek (int 1–7), count (long)]}
     * following the ISO convention (Mon = 1 … Sun = 7).
     * Missing days are filled with zero.</p>
     *
     * @param rows the GROUP BY result rows
     * @return the weekly stats DTO with all 7 days populated
     */
    public WeeklyClaimStatsDTO toWeeklyStatsDTO(List<Object[]> rows) {
        String[] dayNames = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
        long[] buckets = new long[7];

        for (Object[] row : rows) {
            int dow = ((Number) row[0]).intValue(); // ISO: 1 (Mon) – 7 (Sun)
            long count = ((Number) row[1]).longValue();
            if (dow >= 1 && dow <= 7) {
                buckets[dow - 1] = count;
            }
        }

        List<WeeklyClaimStatsDTO.DayCount> data = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            data.add(WeeklyClaimStatsDTO.DayCount.builder()
                    .day(dayNames[i])
                    .claims(buckets[i])
                    .build());
        }

        return WeeklyClaimStatsDTO.builder().data(data).build();
    }
}

