package in.dicepay.reimbursement.controller;

import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import in.dicepay.reimbursement.common.ResourceNotFoundException;
import in.dicepay.reimbursement.config.AppProperties;
import in.dicepay.reimbursement.dto.MessageResponseDTO;
import in.dicepay.reimbursement.dto.SendMessageRequestDTO;
import in.dicepay.reimbursement.util.MediaTypeUtils;
import in.dicepay.reimbursement.dto.UserResponseDTO;
import in.dicepay.reimbursement.security.SecurityUtils;
import in.dicepay.reimbursement.service.ConversationService;
import in.dicepay.reimbursement.service.UserService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;

/**
 * Unified REST controller for authenticated-user operations that do not
 * belong exclusively to the admin or employee claim flows.
 *
 * <h3>Endpoints</h3>
 * <ul>
 *   <li>{@code GET  /users/me}                           — Current user profile</li>
 *   <li>{@code POST /conversations/messages}             — Send a message (auto-creates conversation)</li>
 *   <li>{@code GET  /receipts/{employeeId}/{fileName}}   — Serve a receipt file</li>
 * </ul>
 *
 * <h3>Design</h3>
 * <ul>
 *   <li><b>Thin controller</b> — delegates entirely to service layer;
 *       no business logic here.</li>
 *   <li><b>Constructor injection</b> — all dependencies are final.</li>
 *   <li><b>Structured logging</b> — logs incoming requests for observability.</li>
 *   <li><b>Validation at the boundary</b> — {@code @Valid} / {@code @Validated}
 *       triggers Bean Validation on request bodies.</li>
 * </ul>
 *
 * <h3>Security</h3>
 * <p>All endpoints require authentication (any role) — enforced by
 * {@code anyRequest().authenticated()} in the security config.</p>
 */
@Slf4j
@Validated
@RestController
public class UserController {

    private final UserService userService;
    private final ConversationService conversationService;
    private final Path receiptStorageDir;

    public UserController(
            UserService userService,
            ConversationService conversationService,
            AppProperties appProperties) {
        this.userService = userService;
        this.conversationService = conversationService;
        this.receiptStorageDir = Paths.get(appProperties.getReceipt().getStorageDir()).toAbsolutePath().normalize();
    }

    // ==================================================================
    // GET /users/me — Current user profile
    // ==================================================================

    /**
     * Returns the authenticated user's profile (name, email, role).
     *
     * <p>Uses the JWT subject (userId) to look up the user via
     * {@link UserService#getCurrentUserProfile(UUID)}.</p>
     * @author Nidhishaa
     */
    @GetMapping("/users/me")
    public ResponseEntity<UserResponseDTO> getCurrentUser() {
        UUID userId = SecurityUtils.getCurrentUserId();
        log.info("GET /users/me — userId=[{}]", userId);

        UserResponseDTO profile = userService.getCurrentUserProfile(userId);
        return ResponseEntity.ok(profile);
    }

    // ==================================================================
    // POST /conversations/messages — Send a new message
    // ==================================================================

    /**
     * Sends a new message to a recipient. If no conversation exists between
     * the sender and recipient (optionally scoped to a claim), one is
     * created automatically.
     *
     * @param request the message payload
     * @return the persisted message with HTTP 201 Created
     */
    @PostMapping("/conversations/messages")
    public ResponseEntity<MessageResponseDTO> sendMessage(
            @Valid @RequestBody SendMessageRequestDTO request) {

        UUID senderId = SecurityUtils.getAuthenticatedUserId();
        log.info("POST /conversations/messages — sender=[{}], recipient=[{}], claimId=[{}]",
                senderId, request.getRecipientId(), request.getClaimId());

        MessageResponseDTO response = conversationService.sendMessage(senderId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ==================================================================
    // GET /conversations/claims/{claimId}/messages — Fetch messages
    // ==================================================================

    /**
     * Returns all messages for the conversation scoped to a specific claim,
     * ordered chronologically (oldest first).
     *
     * @param claimId the expense-claim UUID
     * @return the list of messages (empty list if no conversation exists yet)
     */
    @GetMapping("/conversations/claims/{claimId}/messages")
    public ResponseEntity<List<MessageResponseDTO>> getMessagesByClaimId(
            @PathVariable UUID claimId) {

        log.info("GET /conversations/claims/{}/messages", claimId);
        List<MessageResponseDTO> messages = conversationService.getMessagesByClaimId(claimId);
        return ResponseEntity.ok(messages);
    }

    // ==================================================================
    // GET /receipts/{employeeId}/{fileName} — Serve receipt file
    // ==================================================================

    /**
     * Serves a receipt file from the storage directory.
     *
     * <p>The path after {@code /receipts/} is resolved relative to the
     * configured storage base directory. A path-traversal check prevents
     * access to files outside the storage directory.</p>
     *
     * @param employeeId the employee subfolder UUID
     * @param fileName   the receipt file name
     * @return the file as a streaming response with correct Content-Type
     */
    @GetMapping("/receipts/{employeeId}/{fileName:.+}")
    public ResponseEntity<Resource> serveReceipt(
            @PathVariable String employeeId,
            @PathVariable String fileName) {

        log.info("GET /receipts/{}/{}", employeeId, fileName);

        try {
            Path filePath = receiptStorageDir
                    .resolve(employeeId)
                    .resolve(fileName)
                    .normalize();

            // Prevent path traversal attacks
            if (!filePath.startsWith(receiptStorageDir)) {
                log.warn("Path traversal attempt: {}", filePath);
                throw new ResourceNotFoundException("Receipt", fileName);
            }

            if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
                log.warn("Receipt file not found: {}", filePath);
                throw new ResourceNotFoundException("Receipt", fileName);
            }

            Resource resource = new UrlResource(Objects.requireNonNull(filePath.toUri(), "File URI must not be null"));
            MediaType mediaType = Objects.requireNonNull(
                    MediaTypeUtils.resolveMediaType(fileName), "Media type must not be null");

            return ResponseEntity.ok()
                    .contentType(mediaType)
                    .header(HttpHeaders.CACHE_CONTROL, "max-age=86400, immutable")
                    .body(resource);

        } catch (MalformedURLException e) {
            log.error("Malformed receipt file path for {}/{}", employeeId, fileName, e);
            throw new ResourceNotFoundException("Receipt", fileName);
        }
    }
}
