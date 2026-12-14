package in.dicepay.reimbursement.common;

import org.springframework.http.HttpStatus;

/**
 * Thrown when an operation violates a business rule
 * (e.g. reviewing an already-reviewed claim, duplicate email, etc.).
 *
 * <p>Maps to HTTP 409 Conflict.</p>
 */
public class ConflictException extends BusinessException {

    public ConflictException(String message) {
        super(message, HttpStatus.CONFLICT);
    }
}
