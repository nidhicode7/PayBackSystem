package in.dicepay.reimbursement.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * JPA entity representing a conversation thread between an employee and an admin
 * about a specific expense claim.
 *
 * <p>Each conversation is scoped to a single {@link ExpenseClaim} and connects
 * exactly one employee with one admin. Messages within the conversation are
 * stored in the {@link Message} entity.</p>
 *
 * @see Message
 * @see ExpenseClaim
 */
@Entity
@Table(name = "conversations", schema = "public",
        indexes = {
                @Index(name = "conversations_idx_conversations_claim_id", columnList = "claim_id"),
                @Index(name = "conversations_idx_conversations_employee_id", columnList = "employee_id"),
                @Index(name = "conversations_idx_conversations_admin_id", columnList = "admin_id")
        })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
@ToString(exclude = {"claim", "employee", "admin"})
public class Conversation {

    @Id
    @GeneratedValue
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "claim_id",
            foreignKey = @ForeignKey(name = "fk_conversations_claim_id_expense_claims_id"))
    private ExpenseClaim claim;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_conversations_employee_id_users_id"))
    private User employee;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "admin_id", nullable = true,
            foreignKey = @ForeignKey(name = "fk_conversations_admin_id_users_id"))
    private User admin;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}
