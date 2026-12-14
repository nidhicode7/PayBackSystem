package in.dicepay.reimbursement.service;

import java.util.List;
import java.util.UUID;

import in.dicepay.reimbursement.dto.MessageResponseDTO;
import in.dicepay.reimbursement.dto.SendMessageRequestDTO;

/**
 * Service contract for conversation and messaging operations.
 */
public interface ConversationService {

    /**
     * Sends a message from the authenticated user to a recipient.
     *
     * <p>If no conversation exists between the employee and admin
     * (optionally scoped to a claim), one is created automatically
     * before persisting the message.</p>
     *
     * @param senderId the ID of the authenticated user sending the message
     * @param request  the message payload containing recipientId, optional claimId, and message text
     * @return the persisted message as a response DTO
     */
    MessageResponseDTO sendMessage(UUID senderId, SendMessageRequestDTO request);

    /**
     * Returns all messages for the conversation scoped to the given claim,
     * ordered chronologically (oldest first).
     *
     * @param claimId the expense-claim ID
     * @return list of message DTOs (empty list if no conversation exists yet)
     */
    List<MessageResponseDTO> getMessagesByClaimId(UUID claimId);
}
