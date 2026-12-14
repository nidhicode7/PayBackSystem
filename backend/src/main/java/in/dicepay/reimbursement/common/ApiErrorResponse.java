package in.dicepay.reimbursement.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Standardised error response body returned by the global exception handler.
 *
 * <p>Every API error — validation, business-rule, auth, or unexpected — is
 * returned in this shape so that consumers can rely on a single contract.</p>
 *
 * <p>The {@code errors} list is only present for validation failures (field-level
 * detail); it is omitted from the JSON payload when {@code null}.</p>
 *
 * <p>The {@code traceId} is included in every response so that support / ops
 * teams can correlate a user-reported error with server-side logs.</p>
 * @author Nidhishaa 
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiErrorResponse {

    private int status;

    private String error;

    private String message;

    private OffsetDateTime timestamp;

    /**
     * Correlation ID for log tracing. Populated from the request or generated.
     */
    private String traceId;

    /**
     * Field-level validation errors; {@code null} when not applicable.
     */
    private List<ValidationError> errors;

    /**
     * Represents a single field-level validation failure.
     * Immutable by design — never mutated after construction.
     */
    @Getter
    @AllArgsConstructor
    public static class ValidationError {
        private final String field;
        private final String message;
    }
}
