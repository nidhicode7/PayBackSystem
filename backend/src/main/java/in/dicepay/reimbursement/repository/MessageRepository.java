package in.dicepay.reimbursement.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Repository;

import in.dicepay.reimbursement.model.Message;

/**
 * Data-access layer for {@link Message} entities.
 */
@Repository
public interface MessageRepository extends JpaRepository<Message, UUID> {

    /**
     * Returns all messages belonging to the conversation that is scoped
     * to the given claim, ordered chronologically (oldest first).
     * Eagerly fetches the sender to avoid N+1 selects.
     */
    @Query("""
            SELECT m FROM Message m
            JOIN FETCH m.sender
            JOIN FETCH m.conversation c
            WHERE c.claim.id = :claimId
            ORDER BY m.createdAt ASC
            """)
    List<Message> findAllByClaimIdOrderByCreatedAtAsc(@Param("claimId") UUID claimId);

    @Override
    @NonNull
    <S extends Message> S save(@NonNull S entity);
}
