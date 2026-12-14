package in.dicepay.reimbursement.common;

import org.springframework.http.HttpStatus;

/**
 * Thrown when a requested resource (user, claim, etc.) does not exist.
 *
 * <p>Maps to HTTP 404 Not Found.</p>
 *
 * <h3>Example</h3>
 * <pre>{@code
 * throw new ResourceNotFoundException("User", userId);
 * @author Nidhishaa
 * }</pre>
 */
public class ResourceNotFoundException extends BusinessException {

    public ResourceNotFoundException(String resource, Object identifier) {
        super(resource + " not found with identifier: " + identifier, HttpStatus.NOT_FOUND);
    }
}
