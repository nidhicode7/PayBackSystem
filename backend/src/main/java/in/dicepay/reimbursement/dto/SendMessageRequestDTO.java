package in.dicepay.reimbursement.dto;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * DTO for sending a new message within a conversation.
 *
 * <p>If no conversation exists between the employee and admin (optionally
 * scoped to a claim), one is created automatically.</p>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SendMessageRequestDTO {

    /**
     * The ID of the user to whom the message is being sent.
     * Optional for employees — when null, the system admin is auto-resolved.
     */
    private UUID recipientId;

    /**
     * Claim ID to scope the conversation to a specific expense claim.
     */
    @NotNull(message = "Claim ID must be provided")
    private UUID claimId;

    /**
     * The message content.
     */
    @NotBlank(message = "Message content is required")
    @Size(max = 5000, message = "Message must not exceed 5000 characters")
    private String message;
}
