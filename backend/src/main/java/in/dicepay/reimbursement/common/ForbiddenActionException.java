package in.dicepay.reimbursement.common;

import org.springframework.http.HttpStatus;

/**
 * Thrown when the current user does not have permission to perform an action
 * at the <em>application</em> level (e.g. an EMPLOYEE trying to approve claims).
 *
 * <p>Maps to HTTP 403 Forbidden.</p>
 *
 * <p>This is distinct from Spring Security's
 * {@link org.springframework.security.access.AccessDeniedException} which
 * fires at the filter-chain level. Use this exception inside service methods.</p>
 * @author Nidhishaa
 */
public class ForbiddenActionException extends BusinessException {

    public ForbiddenActionException(String message) {
        super(message, HttpStatus.FORBIDDEN);
    }
}
