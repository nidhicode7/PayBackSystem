package in.dicepay.reimbursement.common;

import org.springframework.http.HttpStatus;

/**
 * Exception thrown when authentication credentials are invalid.
 * Example: Incorrect password during login.
 * @author Nidhishaa
 */
public class InvalidCredentialsException extends BusinessException {

    public InvalidCredentialsException(String message) {
        super(message, HttpStatus.UNAUTHORIZED);
    }

    public InvalidCredentialsException(String message, Throwable cause) {
        super(message, HttpStatus.UNAUTHORIZED, cause);
    }
}

