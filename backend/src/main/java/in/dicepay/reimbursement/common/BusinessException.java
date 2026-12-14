package in.dicepay.reimbursement.common;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Base class for all domain / business exceptions in the application.
 *
 * <p>Every concrete subclass carries an {@link HttpStatus} so that the
 * {@link GlobalExceptionHandler} can map it to the correct response code
 * without a cascade of {@code instanceof} checks.</p>
 *
 * <p>Usage: never throw this directly — create a meaningful subclass.</p>
 */
@Getter
public abstract class BusinessException extends RuntimeException {

    private final HttpStatus httpStatus;

    protected BusinessException(String message, HttpStatus httpStatus) {
        super(message);
        this.httpStatus = httpStatus;
    }

    protected BusinessException(String message, HttpStatus httpStatus, Throwable cause) {
        super(message, cause);
        this.httpStatus = httpStatus;
    }
}
