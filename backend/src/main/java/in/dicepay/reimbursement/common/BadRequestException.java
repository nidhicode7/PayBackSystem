package in.dicepay.reimbursement.common;

import org.springframework.http.HttpStatus;

/**
 * Thrown when a client request contains invalid or out-of-range parameters.
 *
 * <p>Maps to HTTP 400 Bad Request.</p>
 * @author Nidhishaa
 */
public class BadRequestException extends BusinessException {

    public BadRequestException(String message) {
        super(message, HttpStatus.BAD_REQUEST);
    }
}
