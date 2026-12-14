package in.dicepay.reimbursement.service;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Method;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ConversationServiceImpl Tests")
@SuppressWarnings("null")
class ConversationServiceImplTest {

    @Mock private ConversationRepository conversationRepository;
    @Mock private MessageRepository messageRepository;
    @Mock private UserRepository userRepository;
    @Mock private ExpenseClaimRepository expenseClaimRepository;
    @Mock private ConversationMapper conversationMapper;

    @InjectMocks private ConversationServiceImpl conversationService;

    private User employee;
    private User admin;
    private ExpenseClaim claim;
    private Conversation conversation;
    private Message message;
    private UUID employeeId, adminId, claimId, convId;

    @BeforeEach
    void setUp() {
        employeeId = UUID.randomUUID();
        adminId = UUID.randomUUID();
        claimId = UUID.randomUUID();
        convId = UUID.randomUUID();

        employee = User.builder().id(employeeId).name("Employee").email("emp@test.com").role(UserRole.EMPLOYEE).build();
        admin = User.builder().id(adminId).name("Admin").email("admin@test.com").role(UserRole.ADMIN).build();
        claim = ExpenseClaim.builder().id(claimId).user(employee).build();
        conversation = Conversation.builder().id(convId).employee(employee).admin(admin).claim(claim).build();
        message = Message.builder().id(UUID.randomUUID()).conversation(conversation).sender(employee).message("Hello").createdAt(OffsetDateTime.now()).build();
    }

    @Test @DisplayName("Send message - Employee to Admin, new conversation created")
    void testSendMessage_NewConversation() {
        SendMessageRequestDTO req = SendMessageRequestDTO.builder()
                .recipientId(adminId).claimId(claimId).message("Hello admin").build();

        when(userRepository.findById(employeeId)).thenReturn(Optional.of(employee));
        when(userRepository.findById(adminId)).thenReturn(Optional.of(admin));
        when(expenseClaimRepository.findById(claimId)).thenReturn(Optional.of(claim));
        when(conversationRepository.findByEmployeeIdAndClaimId(employeeId, claimId)).thenReturn(Optional.empty());
        when(conversationRepository.save(any(Conversation.class))).thenReturn(conversation);
        when(messageRepository.save(any(Message.class))).thenReturn(message);
        when(conversationMapper.toMessageResponseDTO(message)).thenReturn(
                MessageResponseDTO.builder().id(message.getId()).message("Hello admin").build());

        MessageResponseDTO resp = conversationService.sendMessage(employeeId, req);

        assertThat(resp).isNotNull();
        assertThat(resp.getMessage()).isEqualTo("Hello admin");
        verify(conversationRepository).save(any(Conversation.class));
    }

    @Test @DisplayName("Send message - Existing conversation reused")
    void testSendMessage_ExistingConversation() {
        SendMessageRequestDTO req = SendMessageRequestDTO.builder()
                .recipientId(adminId).claimId(claimId).message("Follow up").build();

        when(userRepository.findById(employeeId)).thenReturn(Optional.of(employee));
        when(userRepository.findById(adminId)).thenReturn(Optional.of(admin));
        when(expenseClaimRepository.findById(claimId)).thenReturn(Optional.of(claim));
        when(conversationRepository.findByEmployeeIdAndClaimId(employeeId, claimId)).thenReturn(Optional.of(conversation));
        when(messageRepository.save(any(Message.class))).thenReturn(message);
        when(conversationMapper.toMessageResponseDTO(message)).thenReturn(
                MessageResponseDTO.builder().message("Follow up").build());

        MessageResponseDTO resp = conversationService.sendMessage(employeeId, req);

        assertThat(resp).isNotNull();
        verify(conversationRepository, never()).save(any(Conversation.class));
    }

    @Test @DisplayName("Send message - Self-message rejected")
    void testSendMessage_SelfMessage() {
        SendMessageRequestDTO req = SendMessageRequestDTO.builder()
                .recipientId(employeeId).claimId(claimId).message("To myself").build();

        when(userRepository.findById(employeeId)).thenReturn(Optional.of(employee));

        assertThatThrownBy(() -> conversationService.sendMessage(employeeId, req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("yourself");
    }

    @Test @DisplayName("Send message - Sender not found")
    void testSendMessage_SenderNotFound() {
        UUID unknownId = UUID.randomUUID();
        SendMessageRequestDTO req = SendMessageRequestDTO.builder()
                .recipientId(adminId).claimId(claimId).message("Hi").build();

        when(userRepository.findById(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> conversationService.sendMessage(unknownId, req))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test @DisplayName("Send message - Employee to non-admin rejected")
    void testSendMessage_EmployeeToNonAdmin() {
        User otherEmployee = User.builder().id(UUID.randomUUID()).role(UserRole.EMPLOYEE).build();
        SendMessageRequestDTO req = SendMessageRequestDTO.builder()
                .recipientId(otherEmployee.getId()).claimId(claimId).message("Hi").build();

        when(userRepository.findById(employeeId)).thenReturn(Optional.of(employee));
        when(userRepository.findById(otherEmployee.getId())).thenReturn(Optional.of(otherEmployee));

        assertThatThrownBy(() -> conversationService.sendMessage(employeeId, req))
                .isInstanceOf(BadRequestException.class);
    }

    @Test @DisplayName("Send message - Admin without employee recipient rejected")
    void testSendMessage_AdminWithoutRecipient() {
        SendMessageRequestDTO req = SendMessageRequestDTO.builder()
                .claimId(claimId).message("Hi").build(); // No recipientId

        when(userRepository.findById(adminId)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> conversationService.sendMessage(adminId, req))
                .isInstanceOf(BadRequestException.class);
    }

    @Test @DisplayName("Send message - Claim not found")
    void testSendMessage_ClaimNotFound() {
        SendMessageRequestDTO req = SendMessageRequestDTO.builder()
                .recipientId(adminId).claimId(claimId).message("Hi").build();

        when(userRepository.findById(employeeId)).thenReturn(Optional.of(employee));
        when(userRepository.findById(adminId)).thenReturn(Optional.of(admin));
        when(expenseClaimRepository.findById(claimId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> conversationService.sendMessage(employeeId, req))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test @DisplayName("Get messages by claim ID - Success")
    void testGetMessagesByClaimId() {
        when(expenseClaimRepository.findById(claimId)).thenReturn(Optional.of(claim));
        when(messageRepository.findAllByClaimIdOrderByCreatedAtAsc(claimId)).thenReturn(List.of(message));
        when(conversationMapper.toMessageResponseDTO(message)).thenReturn(
                MessageResponseDTO.builder().message("Hello").build());

        List<MessageResponseDTO> result = conversationService.getMessagesByClaimId(claimId);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getMessage()).isEqualTo("Hello");
    }

    @Test @DisplayName("Get messages - Claim not found")
    void testGetMessagesByClaimId_ClaimNotFound() {
        when(expenseClaimRepository.findById(claimId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> conversationService.getMessagesByClaimId(claimId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test @DisplayName("Send message - Employee without recipientId, no admin set")
    void testSendMessage_EmployeeNoRecipient() {
        SendMessageRequestDTO req = SendMessageRequestDTO.builder()
                .claimId(claimId).message("Hi admin").build(); // No recipientId

        when(userRepository.findById(employeeId)).thenReturn(Optional.of(employee));
        when(expenseClaimRepository.findById(claimId)).thenReturn(Optional.of(claim));
        when(conversationRepository.findByEmployeeIdAndClaimId(employeeId, claimId)).thenReturn(Optional.empty());
        when(conversationRepository.save(any(Conversation.class))).thenReturn(conversation);
        when(messageRepository.save(any(Message.class))).thenReturn(message);
        when(conversationMapper.toMessageResponseDTO(message)).thenReturn(
                MessageResponseDTO.builder().message("Hi admin").build());

        MessageResponseDTO resp = conversationService.sendMessage(employeeId, req);

        assertThat(resp).isNotNull();
    }

    @Test @DisplayName("Send message - Admin to Employee, existing conversation gets admin assigned")
    void testSendMessage_AdminToEmployee_UpdatesConversation() {
        // Existing conversation has no admin set
        Conversation noAdminConv = Conversation.builder()
                .id(convId).employee(employee).admin(null).claim(claim).build();

        SendMessageRequestDTO req = SendMessageRequestDTO.builder()
                .recipientId(employeeId).claimId(claimId).message("Reviewing your claim").build();

        when(userRepository.findById(adminId)).thenReturn(Optional.of(admin));
        when(userRepository.findById(employeeId)).thenReturn(Optional.of(employee));
        when(expenseClaimRepository.findById(claimId)).thenReturn(Optional.of(claim));
        when(conversationRepository.findByEmployeeIdAndClaimId(employeeId, claimId))
                .thenReturn(Optional.of(noAdminConv));
        when(conversationRepository.save(noAdminConv)).thenReturn(noAdminConv);
        when(messageRepository.save(any(Message.class))).thenReturn(message);
        when(conversationMapper.toMessageResponseDTO(message)).thenReturn(
                MessageResponseDTO.builder().message("Reviewing your claim").build());

        MessageResponseDTO resp = conversationService.sendMessage(adminId, req);

        assertThat(resp).isNotNull();
        // Verify admin was assigned to conversation
        verify(conversationRepository).save(noAdminConv);
    }

    @Test @DisplayName("Send message - Admin to non-employee rejected")
    void testSendMessage_AdminToAdmin() {
        User otherAdmin = User.builder().id(UUID.randomUUID()).role(UserRole.ADMIN).name("Admin2").build();
        SendMessageRequestDTO req = SendMessageRequestDTO.builder()
                .recipientId(otherAdmin.getId()).claimId(claimId).message("Hi").build();

        when(userRepository.findById(adminId)).thenReturn(Optional.of(admin));
        when(userRepository.findById(otherAdmin.getId())).thenReturn(Optional.of(otherAdmin));

        assertThatThrownBy(() -> conversationService.sendMessage(adminId, req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("valid employee");
    }

    @Test @DisplayName("Send message - User with null role throws BadRequest")
    void testSendMessage_NullRole() {
        User noRoleUser = User.builder().id(UUID.randomUUID()).name("NoRole").email("norole@test.com").role(null).build();
        SendMessageRequestDTO req = SendMessageRequestDTO.builder()
                .recipientId(adminId).claimId(claimId).message("Hi").build();

        when(userRepository.findById(noRoleUser.getId())).thenReturn(Optional.of(noRoleUser));
        when(userRepository.findById(adminId)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> conversationService.sendMessage(noRoleUser.getId(), req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Cannot determine role");
    }

    @Test @DisplayName("Send message - Recipient not found throws ResourceNotFoundException")
    void testSendMessage_RecipientNotFound() {
        UUID unknownRecipientId = UUID.randomUUID();
        SendMessageRequestDTO req = SendMessageRequestDTO.builder()
                .recipientId(unknownRecipientId).claimId(claimId).message("Hi").build();

        when(userRepository.findById(employeeId)).thenReturn(Optional.of(employee));
        when(userRepository.findById(unknownRecipientId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> conversationService.sendMessage(employeeId, req))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ---- findOrCreateConversation private method via reflection ----

    @Test @DisplayName("findOrCreateConversation - Claim is null, admin is not null, finds existing")
    void testFindOrCreateConversation_NullClaim_WithAdmin() throws Exception {
        Method method = ConversationServiceImpl.class.getDeclaredMethod(
                "findOrCreateConversation", User.class, User.class, ExpenseClaim.class);
        method.setAccessible(true);

        when(conversationRepository.findByEmployeeIdAndAdminIdAndClaimIsNull(employeeId, adminId))
                .thenReturn(Optional.of(conversation));

        Conversation result = (Conversation) method.invoke(conversationService, employee, admin, null);

        assertThat(result).isEqualTo(conversation);
        verify(conversationRepository).findByEmployeeIdAndAdminIdAndClaimIsNull(employeeId, adminId);
    }

    @Test @DisplayName("findOrCreateConversation - Claim is null, admin is null, returns empty and creates new")
    void testFindOrCreateConversation_NullClaim_NullAdmin() throws Exception {
        Method method = ConversationServiceImpl.class.getDeclaredMethod(
                "findOrCreateConversation", User.class, User.class, ExpenseClaim.class);
        method.setAccessible(true);

        Conversation newConv = Conversation.builder().id(UUID.randomUUID()).employee(employee).build();
        when(conversationRepository.save(any(Conversation.class))).thenReturn(newConv);

        Conversation result = (Conversation) method.invoke(conversationService, employee, null, null);

        assertThat(result).isEqualTo(newConv);
        verify(conversationRepository).save(any(Conversation.class));
    }

    @Test @DisplayName("findOrCreateConversation - Claim is null, admin not null, no existing, creates new")
    void testFindOrCreateConversation_NullClaim_WithAdmin_NotFound() throws Exception {
        Method method = ConversationServiceImpl.class.getDeclaredMethod(
                "findOrCreateConversation", User.class, User.class, ExpenseClaim.class);
        method.setAccessible(true);

        when(conversationRepository.findByEmployeeIdAndAdminIdAndClaimIsNull(employeeId, adminId))
                .thenReturn(Optional.empty());

        Conversation newConv = Conversation.builder().id(UUID.randomUUID()).employee(employee).admin(admin).build();
        when(conversationRepository.save(any(Conversation.class))).thenReturn(newConv);

        Conversation result = (Conversation) method.invoke(conversationService, employee, admin, null);

        assertThat(result).isEqualTo(newConv);
        verify(conversationRepository).save(any(Conversation.class));
    }
}
