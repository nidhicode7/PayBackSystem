package in.dicepay.reimbursement.mapper;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import in.dicepay.reimbursement.dto.MessageResponseDTO;
import in.dicepay.reimbursement.model.Message;

/**
 * Maps between {@link Message} entity and message DTOs.
 */
@Component
public class ConversationMapper {

    private static final Logger log = LoggerFactory.getLogger(ConversationMapper.class);

    /**
     * Converts a {@link Message} entity to a {@link MessageResponseDTO}.
     *
     * @param message the message entity (with sender eagerly available)
     * @return the response DTO
     */
    public MessageResponseDTO toMessageResponseDTO(Message message) {
        log.debug("Mapping Message entity to MessageResponseDTO — messageId: {}", message.getId());
        UUID conversationId = null;
        if (message.getConversation() != null) {
            conversationId = message.getConversation().getId();
        }

        UUID senderId = null;
        String senderName = null;
        if (message.getSender() != null) {
            senderId = message.getSender().getId();
            senderName = message.getSender().getName();
        }

        return MessageResponseDTO.builder()
                .id(message.getId())
                .conversationId(conversationId)
                .senderId(senderId)
                .senderName(senderName)
                .message(message.getMessage())
                .createdAt(message.getCreatedAt())
                .build();
    }
}
