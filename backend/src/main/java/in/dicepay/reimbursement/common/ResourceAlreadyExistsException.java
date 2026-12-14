package in.dicepay.reimbursement.common;

import org.springframework.http.HttpStatus;

/**
 * Exception thrown when attempting to create a resource that already exists.
 * Example: Creating user with email that already exists.
 *  @author Nidhishaa
 */
public class ResourceAlreadyExistsException extends BusinessException {

    public ResourceAlreadyExistsException(String message) {
        super(message, HttpStatus.CONFLICT);
    }

    public ResourceAlreadyExistsException(String message, Throwable cause) {
        super(message, HttpStatus.CONFLICT, cause);
    }
}

