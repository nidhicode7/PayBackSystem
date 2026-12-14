package in.dicepay.reimbursement.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Repository;

import in.dicepay.reimbursement.model.Conversation;

/**
 * Data-access layer for {@link Conversation} entities.
 */
@Repository
public interface ConversationRepository extends JpaRepository<Conversation, UUID> {

    /**
     * Finds an existing conversation between an employee and an admin
     * scoped to a specific claim. Eagerly fetches associated users
     * to avoid N+1 selects.
     */
    @Query("""
            SELECT c FROM Conversation c
            LEFT JOIN FETCH c.employee
            LEFT JOIN FETCH c.admin
            LEFT JOIN FETCH c.claim
            WHERE c.employee.id = :employeeId
              AND c.admin.id = :adminId
              AND c.claim.id = :claimId
            """)
    Optional<Conversation> findByEmployeeIdAndAdminIdAndClaimId(
            @Param("employeeId") UUID employeeId,
            @Param("adminId") UUID adminId,
            @Param("claimId") UUID claimId);

    /**
     * Finds an existing conversation for an employee scoped to a specific claim,
     * regardless of which admin (if any) is assigned. This supports the case
     * where a conversation was started before an admin reviewed the claim.
     */
    @Query("""
            SELECT c FROM Conversation c
            LEFT JOIN FETCH c.employee
            LEFT JOIN FETCH c.admin
            LEFT JOIN FETCH c.claim
            WHERE c.employee.id = :employeeId
              AND c.claim.id = :claimId
            """)
    Optional<Conversation> findByEmployeeIdAndClaimId(
            @Param("employeeId") UUID employeeId,
            @Param("claimId") UUID claimId);

    /**
     * Finds an existing conversation between an employee and an admin
     * that is not scoped to any claim. Eagerly fetches associated users
     * to avoid N+1 selects.
     */
    @Query("""
            SELECT c FROM Conversation c
            LEFT JOIN FETCH c.employee
            LEFT JOIN FETCH c.admin
            WHERE c.employee.id = :employeeId
              AND c.admin.id = :adminId
              AND c.claim IS NULL
            """)
    Optional<Conversation> findByEmployeeIdAndAdminIdAndClaimIsNull(
            @Param("employeeId") UUID employeeId,
            @Param("adminId") UUID adminId);

    @Override
    @NonNull
    <S extends Conversation> S save(@NonNull S entity);
}
