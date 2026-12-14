package in.dicepay.reimbursement.dto;

import in.dicepay.reimbursement.enums.UserRole;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * DTO for returning user information in API responses.
 * Excludes sensitive fields like password hash.
 * @author Nidhishaa
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserResponseDTO {

    private UUID id;

    private String name;

    private String email;

    private UserRole role;

    private OffsetDateTime createdAt;
}
