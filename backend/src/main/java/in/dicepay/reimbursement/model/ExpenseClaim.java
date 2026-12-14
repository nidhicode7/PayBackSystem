package in.dicepay.reimbursement.model;

import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.enums.ExpenseCategory;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * JPA entity representing the "expense_claims" table.
 *
 * <p>Database-level CHECK constraints enforce:
 * <ul>
 *   <li>{@code amount > 0}</li>
 *   <li>PENDING claims must have {@code reviewed_by} and {@code reviewed_at} as NULL</li>
 *   <li>APPROVED / REJECTED / REQUEST_FOR_REOPENING claims must have {@code reviewed_by} and {@code reviewed_at} as NOT NULL</li>
 * </ul>
 * Application-level validation mirrors these rules via
 * {@link in.dicepay.reimbursement.validation.ValidExpenseClaim}, triggered
 * explicitly in the service layer before persist.
 * </p>
 */
@Entity
@Table(
        name = "expense_claims",
        schema = "public",
        indexes = {
                @Index(name = "expense_claims_idx_expense_claims_created", columnList = "created_at"),
                @Index(name = "expense_claims_idx_expense_claims_amount", columnList = "amount"),
                @Index(name = "expense_claims_idx_expense_claims_expense_date", columnList = "expense_date"),
                @Index(name = "expense_claims_idx_expense_claims_expense_type", columnList = "expense_type"),
                @Index(name = "expense_claims_idx_expense_claims_user_created", columnList = "user_id, created_at"),
                @Index(name = "expense_claims_idx_expense_claims_reviewed_by", columnList = "reviewed_by"),
                @Index(name = "expense_claims_idx_expense_claims_status_created", columnList = "status, created_at"),
                @Index(name = "expense_claims_idx_expense_claims_status", columnList = "status"),
                @Index(name = "expense_claims_idx_expense_claims_user_id", columnList = "user_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
@ToString(exclude = {"user", "reviewedBy"})
public class ExpenseClaim {

    @Id
    @GeneratedValue
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    /**
     * The employee who submitted this claim.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_expense_claims_user_id_users_id"))
    private User user;

    @Column(name = "title", nullable = false)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "expense_type", nullable = false, columnDefinition = "expense_category")
    private ExpenseCategory expenseType;

    @Column(name = "amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Basic(fetch = FetchType.LAZY)
    @Column(name = "description", nullable = false, columnDefinition = "text")
    private String description;

    @Column(name = "expense_date", nullable = false)
    private LocalDate expenseDate;

    @Basic(fetch = FetchType.LAZY)
    @Column(name = "receipt_path", columnDefinition = "text")
    private String receiptPath;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, columnDefinition = "claim_status")
    private ClaimStatus status;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

  
    @UpdateTimestamp
    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;

    @Basic(fetch = FetchType.LAZY)
    @Column(name = "admin_comment", columnDefinition = "text")
    private String adminComment;

    /**
     * The admin who reviewed this claim. Must be NULL when status is PENDING.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by", foreignKey = @ForeignKey(name = "fk_expense_claims_reviewed_by_users_id"))
    private User reviewedBy;

    @Column(name = "reviewed_at")
    private OffsetDateTime reviewedAt;

    @Column(name = "blocked", nullable = false)
    @Builder.Default
    private boolean blocked = false;

    /**
     * Optimistic-locking version field. JPA auto-increments this on
     * every update and throws {@link jakarta.persistence.OptimisticLockException}
     * if a concurrent modification is detected.
     */
    @Version
    @Column(name = "version")
    @Builder.Default
    private Long version = 0L;
}
