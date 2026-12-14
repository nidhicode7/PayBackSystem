package in.dicepay.reimbursement.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import in.dicepay.reimbursement.common.BadRequestException;
import in.dicepay.reimbursement.common.ResourceNotFoundException;
import in.dicepay.reimbursement.dto.MessageResponseDTO;
import in.dicepay.reimbursement.dto.SendMessageRequestDTO;
import in.dicepay.reimbursement.enums.UserRole;
import in.dicepay.reimbursement.mapper.ConversationMapper;
import in.dicepay.reimbursement.model.Conversation;
import in.dicepay.reimbursement.model.ExpenseClaim;
import in.dicepay.reimbursement.model.Message;
import in.dicepay.reimbursement.model.User;
import in.dicepay.reimbursement.repository.ConversationRepository;
import in.dicepay.reimbursement.repository.ExpenseClaimRepository;
import in.dicepay.reimbursement.repository.MessageRepository;
import in.dicepay.reimbursement.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;

/**
 * Implementation of {@link ConversationService} containing business logic
 * for conversation and messaging operations.
 *
 * <ul>
 *   <li><b>Constructor injection</b> — all dependencies are final and injected
 *       via Lombok {@code @RequiredArgsConstructor}.</li>
 *   <li><b>Structured logging</b> — logs key operations for traceability.</li>
 *   <li><b>Transactional boundaries</b> — write operations are wrapped in
 *       {@code @Transactional} to ensure atomicity.</li>
 *   <li><b>Conversation upsert</b> — finds an existing conversation or creates
 *       a new one before persisting the message, ensuring no duplicate
 *       conversations between the same participants for the same claim.</li>
 * </ul>
 */
@Slf4j
@Service
@SuppressWarnings("null")
public class ConversationServiceImpl implements ConversationService {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ExpenseClaimRepository expenseClaimRepository;
    private final ConversationMapper conversationMapper;

    public ConversationServiceImpl(ConversationRepository conversationRepository,
                                   MessageRepository messageRepository,
                                   UserRepository userRepository,
                                   ExpenseClaimRepository expenseClaimRepository,
                                   ConversationMapper conversationMapper) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.expenseClaimRepository = expenseClaimRepository;
        this.conversationMapper = conversationMapper;
    }

    /**
     * {@inheritDoc}
     *
     * <p><b>Logic flow:</b></p>
     * <ol>
     *   <li>Load sender and recipient users from the DB; fail if either does not exist.</li>
     *   <li>Determine which user is the employee and which is the admin.
     *       Exactly one of each role is required.</li>
     *   <li>If a {@code claimId} is provided, verify the claim exists.</li>
     *   <li>Find an existing conversation between the employee and admin
     *       (scoped to the claim if provided); create one if none exists.</li>
     *   <li>Persist the message linked to the conversation and sender.</li>
     * </ol>
     */
    @Override
    @Transactional
    public MessageResponseDTO sendMessage(UUID senderId, SendMessageRequestDTO request) {
        log.info("Sending message from user [{}] to user [{}], claimId=[{}]",
                senderId, request.getRecipientId(), request.getClaimId());

        // 1. Load sender
        User sender = findUserOrAdmin(senderId);

        // 2. Resolve recipient — auto-resolve admin if recipientId is null and sender is EMPLOYEE
        User recipient = null;
        if (request.getRecipientId() != null) {
            if (senderId.equals(request.getRecipientId())) {
                throw new BadRequestException("Cannot send a message to yourself");
            }
            recipient = findUserOrAdmin(request.getRecipientId());
        }

        // 3. Resolve employee and admin roles
        User employee;
        User admin = null;

        UserRole senderRole = sender.getRole();
        if (senderRole == null) {
            throw new BadRequestException("Cannot determine role for sender");
        }

        if (senderRole == UserRole.EMPLOYEE) {
            employee = sender;
            if (recipient != null) {
                if (recipient.getRole() != UserRole.ADMIN) {
                    throw new BadRequestException(
                            "A conversation requires exactly one EMPLOYEE and one ADMIN participant");
                }
                admin = recipient;
            }
            // admin stays null when no recipientId was provided — conversation created without admin
        } else if (senderRole == UserRole.ADMIN) {
            admin = sender;
            if (recipient == null || recipient.getRole() != UserRole.EMPLOYEE) {
                throw new BadRequestException(
                        "Admin must specify a valid employee as the recipient");
            }
            employee = recipient;
        } else {
            throw new BadRequestException(
                    "A conversation requires exactly one EMPLOYEE and one ADMIN participant");
        }

        // 4. Load the claim
        ExpenseClaim claim = expenseClaimRepository.findById(request.getClaimId())
                .orElseThrow(() -> new ResourceNotFoundException("ExpenseClaim", request.getClaimId()));

        // 5. Find or create the conversation
        Conversation conversation = findOrCreateConversation(employee, admin, claim);

        // 6. Create and persist the message
        Message message = Message.builder()
                .conversation(conversation)
                .sender(sender)
                .message(request.getMessage())
                .build();

        Message saved = messageRepository.save(message);
        log.info("Message [{}] persisted in conversation [{}]", saved.getId(), conversation.getId());

        return conversationMapper.toMessageResponseDTO(saved);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public List<MessageResponseDTO> getMessagesByClaimId(UUID claimId) {
        log.info("Fetching conversation messages for claimId=[{}]", claimId);

        // Verify the claim exists
        expenseClaimRepository.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("ExpenseClaim", claimId));

        List<Message> messages = messageRepository.findAllByClaimIdOrderByCreatedAtAsc(claimId);
        log.debug("Found {} messages for claimId=[{}]", messages.size(), claimId);

        return messages.stream()
                .map(conversationMapper::toMessageResponseDTO)
                .toList();
    }

    // ----------------------------------------------------------------
    // Internal helpers
    // ----------------------------------------------------------------

    /**
     * Finds an existing conversation between the employee and admin
     * (optionally scoped to a claim), or creates a new one.
     */
    /**
     * Resolves a user by ID. Falls back to looking up by the deterministic admin UUID
     * in the database (the admin is seeded at startup by DatabaseInitializer).
     */
    private User findUserOrAdmin(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> {
                    log.warn("User not found in DB: {}", userId);
                    return new ResourceNotFoundException("User", userId);
                });
    }

    private Conversation findOrCreateConversation(User employee, User admin, ExpenseClaim claim) {
        Optional<Conversation> existing;

        if (claim != null) {
            // First, try to find any existing conversation for this employee + claim
            // (regardless of admin — covers the case where admin was null initially)
            existing = conversationRepository
                    .findByEmployeeIdAndClaimId(employee.getId(), claim.getId());

            // If an existing conversation is found and admin is now known, update the conversation
            if (existing.isPresent() && admin != null && existing.get().getAdmin() == null) {
                existing.get().setAdmin(admin);
                conversationRepository.save(existing.get());
                log.info("Updated conversation [{}] with admin [{}]", existing.get().getId(), admin.getId());
            }
        } else {
            if (admin != null) {
                existing = conversationRepository
                        .findByEmployeeIdAndAdminIdAndClaimIsNull(employee.getId(), admin.getId());
            } else {
                existing = Optional.empty();
            }
        }

        if (existing.isPresent()) {
            log.debug("Found existing conversation [{}]", existing.get().getId());
            return existing.get();
        }

        Conversation newConversation = Conversation.builder()
                .employee(employee)
                .admin(admin)
                .claim(claim)
                .build();

        Conversation saved = conversationRepository.save(newConversation);
        log.info("Created new conversation [{}] between employee [{}] and admin [{}], claimId=[{}]",
                saved.getId(), employee.getId(),
                admin != null ? admin.getId() : "none",
                claim != null ? claim.getId() : "none");

        return saved;
    }
}
