package in.dicepay.reimbursement.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response after successful credentials verification, before OTP verification.
 * Client must now verify OTP to get the actual tokens.
 * @author Nidhishaa
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OtpSentResponse {
    private String message;
    private String email;
    private int expirySeconds;
    private int maxAttempts;
}
