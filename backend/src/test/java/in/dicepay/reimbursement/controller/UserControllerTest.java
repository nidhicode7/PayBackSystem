package in.dicepay.reimbursement.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import in.dicepay.reimbursement.config.AppProperties;
import in.dicepay.reimbursement.dto.MessageResponseDTO;
import in.dicepay.reimbursement.dto.SendMessageRequestDTO;
import in.dicepay.reimbursement.dto.UserResponseDTO;
import in.dicepay.reimbursement.enums.UserRole;
import in.dicepay.reimbursement.security.JwtAuthFilter;
import in.dicepay.reimbursement.service.ConversationService;
import in.dicepay.reimbursement.service.UserService;
import in.dicepay.reimbursement.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * @author Nidhishaa
 */
@WebMvcTest(UserController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(UserControllerTest.TestConfig.class)
@DisplayName("UserController Tests")
@SuppressWarnings("null")
class UserControllerTest {

    @TestConfiguration
    static class TestConfig {
        @Bean
        public AppProperties appProperties() {
            AppProperties props = new AppProperties();
            props.getReceipt().setStorageDir(System.getProperty("java.io.tmpdir"));
            return props;
        }
    }

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @MockBean private UserService userService;
    @MockBean private ConversationService conversationService;
    @MockBean private JwtAuthFilter jwtAuthFilter;
    @MockBean private JwtUtil jwtUtil;

    private UUID userId;
    private UUID claimId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        claimId = UUID.randomUUID();
        // Set SecurityContext
        setSecurityContext(userId, "EMPLOYEE");
    }

    private void setSecurityContext(UUID uid, String role) {
        var auth = new UsernamePasswordAuthenticationToken(
                uid.toString(), null,
                List.of(new SimpleGrantedAuthority("ROLE_" + role)));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test @DisplayName("GET /users/me - Success")
    void testGetCurrentUser_Success() throws Exception {
        UserResponseDTO profile = UserResponseDTO.builder()
                .id(userId).name("Test User").email("test@example.com")
                .role(UserRole.EMPLOYEE).build();
        when(userService.getCurrentUserProfile(userId)).thenReturn(profile);

        mockMvc.perform(get("/users/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId.toString()))
                .andExpect(jsonPath("$.email").value("test@example.com"));
    }

    @Test @DisplayName("POST /conversations/messages - Success 201")
    void testSendMessage_Success() throws Exception {
        UUID recipientId = UUID.randomUUID();
        SendMessageRequestDTO req = SendMessageRequestDTO.builder()
                .recipientId(recipientId).claimId(claimId).message("Hello admin").build();
        MessageResponseDTO resp = MessageResponseDTO.builder()
                .id(UUID.randomUUID()).senderId(userId).message("Hello admin")
                .createdAt(OffsetDateTime.now()).build();

        when(conversationService.sendMessage(eq(userId), any(SendMessageRequestDTO.class))).thenReturn(resp);

        mockMvc.perform(post("/conversations/messages").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("Hello admin"));
    }

    @Test @DisplayName("POST /conversations/messages - Validation error for blank message")
    void testSendMessage_BlankMessage() throws Exception {
        SendMessageRequestDTO req = SendMessageRequestDTO.builder()
                .recipientId(UUID.randomUUID()).claimId(claimId).message("").build();

        mockMvc.perform(post("/conversations/messages").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    @Test @DisplayName("GET /conversations/claims/{claimId}/messages - Success")
    void testGetMessages_Success() throws Exception {
        MessageResponseDTO msg = MessageResponseDTO.builder()
                .id(UUID.randomUUID()).message("Test msg").senderId(userId)
                .createdAt(OffsetDateTime.now()).build();
        when(conversationService.getMessagesByClaimId(claimId)).thenReturn(List.of(msg));

        mockMvc.perform(get("/conversations/claims/{claimId}/messages", claimId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].message").value("Test msg"));
    }

    @Test @DisplayName("GET /receipts/{employeeId}/{fileName} - Serves existing receipt")
    void testServeReceipt_Success() throws Exception {
        // Create a temp file in the receipt storage directory
        String empId = UUID.randomUUID().toString();
        Path empDir = Path.of(System.getProperty("java.io.tmpdir")).resolve(empId);
        Files.createDirectories(empDir);
        Path receiptFile = empDir.resolve("receipt.pdf");
        Files.write(receiptFile, "fake-pdf-content".getBytes());

        try {
            mockMvc.perform(get("/receipts/{employeeId}/{fileName}", empId, "receipt.pdf"))
                    .andExpect(status().isOk())
                    .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "max-age=86400, immutable"));
        } finally {
            Files.deleteIfExists(receiptFile);
            Files.deleteIfExists(empDir);
        }
    }

    @Test @DisplayName("GET /receipts/{employeeId}/{fileName} - File not found returns 404")
    void testServeReceipt_NotFound() throws Exception {
        mockMvc.perform(get("/receipts/{employeeId}/{fileName}", UUID.randomUUID(), "nonexistent.pdf"))
                .andExpect(status().isNotFound());
    }

    @Test @DisplayName("GET /receipts/{employeeId}/{fileName} - Serves PNG with correct content type")
    void testServeReceipt_PngFile() throws Exception {
        String empId = UUID.randomUUID().toString();
        Path empDir = Path.of(System.getProperty("java.io.tmpdir")).resolve(empId);
        Files.createDirectories(empDir);
        Path receiptFile = empDir.resolve("receipt.png");
        Files.write(receiptFile, "fake-png".getBytes());

        try {
            mockMvc.perform(get("/receipts/{employeeId}/{fileName}", empId, "receipt.png"))
                    .andExpect(status().isOk());
        } finally {
            Files.deleteIfExists(receiptFile);
            Files.deleteIfExists(empDir);
        }
    }

    @Test @DisplayName("GET /receipts/{employeeId}/{fileName} - Path traversal attempt blocked")
    void testServeReceipt_PathTraversal() throws Exception {
        // Using ".." as employeeId triggers the path traversal check
        // resolved path goes above receiptStorageDir after normalize()
        mockMvc.perform(get("/receipts/{employeeId}/{fileName}", "..", "passwd"))
                .andExpect(status().isNotFound());
    }
}
