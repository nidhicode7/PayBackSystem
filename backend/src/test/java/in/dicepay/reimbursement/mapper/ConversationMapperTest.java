package in.dicepay.reimbursement.mapper;

import in.dicepay.reimbursement.dto.MessageResponseDTO;
import in.dicepay.reimbursement.model.Conversation;
import in.dicepay.reimbursement.model.Message;
import in.dicepay.reimbursement.model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@DisplayName("ConversationMapper Tests")
class ConversationMapperTest {

    private final ConversationMapper mapper = new ConversationMapper();

    @Test @DisplayName("toMessageResponseDTO - Maps all fields")
    void testToMessageResponseDTO_AllFields() {
        UUID convId = UUID.randomUUID();
        UUID senderId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.now();

        User sender = User.builder().id(senderId).name("John").build();
        Conversation conversation = Conversation.builder().id(convId).build();

        Message message = Message.builder()
                .id(messageId)
                .conversation(conversation)
                .sender(sender)
                .message("Hello there")
                .createdAt(now)
                .build();

        MessageResponseDTO dto = mapper.toMessageResponseDTO(message);

        assertThat(dto.getId()).isEqualTo(messageId);
        assertThat(dto.getConversationId()).isEqualTo(convId);
        assertThat(dto.getSenderId()).isEqualTo(senderId);
        assertThat(dto.getSenderName()).isEqualTo("John");
        assertThat(dto.getMessage()).isEqualTo("Hello there");
        assertThat(dto.getCreatedAt()).isEqualTo(now);
    }

    @Test @DisplayName("toMessageResponseDTO - Null conversation")
    void testToMessageResponseDTO_NullConversation() {
        User sender = User.builder().id(UUID.randomUUID()).name("Test").build();
        Message message = Message.builder()
                .id(UUID.randomUUID())
                .conversation(null)
                .sender(sender)
                .message("Hi")
                .build();

        MessageResponseDTO dto = mapper.toMessageResponseDTO(message);

        assertThat(dto.getConversationId()).isNull();
    }

    @Test @DisplayName("toMessageResponseDTO - Null sender")
    void testToMessageResponseDTO_NullSender() {
        Conversation conv = Conversation.builder().id(UUID.randomUUID()).build();
        Message message = Message.builder()
                .id(UUID.randomUUID())
                .conversation(conv)
                .sender(null)
                .message("System message")
                .build();

        MessageResponseDTO dto = mapper.toMessageResponseDTO(message);

        assertThat(dto.getSenderId()).isNull();
        assertThat(dto.getSenderName()).isNull();
    }

    @Test @DisplayName("toMessageResponseDTO - Both null conversation and sender")
    void testToMessageResponseDTO_BothNull() {
        Message message = Message.builder()
                .id(UUID.randomUUID())
                .conversation(null)
                .sender(null)
                .message("Orphan message")
                .build();

        MessageResponseDTO dto = mapper.toMessageResponseDTO(message);

        assertThat(dto.getConversationId()).isNull();
        assertThat(dto.getSenderId()).isNull();
        assertThat(dto.getSenderName()).isNull();
        assertThat(dto.getMessage()).isEqualTo("Orphan message");
    }
}
