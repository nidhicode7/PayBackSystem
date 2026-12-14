package in.dicepay.reimbursement.common;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.*;

/**
 * @author Nidhishaa
 */
@DisplayName("Exception Coverage Tests")
class ExceptionCoverageTest {

    // ---- InvalidCredentialsException ----
    /**
 * @author Nidhishaa
 */

    @Test
    @DisplayName("InvalidCredentialsException - Message constructor")
    void testInvalidCredentials_Message() {
        InvalidCredentialsException ex = new InvalidCredentialsException("bad creds");
        assertThat(ex.getMessage()).isEqualTo("bad creds");
        assertThat(ex.getHttpStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("InvalidCredentialsException - Message + cause constructor")
    void testInvalidCredentials_MessageAndCause() {
        RuntimeException cause = new RuntimeException("root");
        InvalidCredentialsException ex = new InvalidCredentialsException("bad", cause);
        assertThat(ex.getMessage()).isEqualTo("bad");
        assertThat(ex.getCause()).isEqualTo(cause);
        assertThat(ex.getHttpStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    // ---- ResourceAlreadyExistsException ----
    /**
 * @author Nidhishaa
 */

    @Test
    @DisplayName("ResourceAlreadyExistsException - Message constructor")
    void testResourceAlreadyExists_Message() {
        ResourceAlreadyExistsException ex = new ResourceAlreadyExistsException("duplicate");
        assertThat(ex.getMessage()).isEqualTo("duplicate");
        assertThat(ex.getHttpStatus()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    @DisplayName("ResourceAlreadyExistsException - Message + cause constructor")
    void testResourceAlreadyExists_MessageAndCause() {
        RuntimeException cause = new RuntimeException("root");
        ResourceAlreadyExistsException ex = new ResourceAlreadyExistsException("dup", cause);
        assertThat(ex.getMessage()).isEqualTo("dup");
        assertThat(ex.getCause()).isEqualTo(cause);
        assertThat(ex.getHttpStatus()).isEqualTo(HttpStatus.CONFLICT);
    }

    // ---- ResourceNotFoundException ----

    @Test
    @DisplayName("ResourceNotFoundException - Has NOT_FOUND status")
    void testResourceNotFound() {
        ResourceNotFoundException ex = new ResourceNotFoundException("User", "123");
        assertThat(ex.getHttpStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(ex.getMessage()).contains("User");
    }

    // ---- BadRequestException ----
/**
 * @author Nidhishaa
 */
    @Test
    @DisplayName("BadRequestException - Has BAD_REQUEST status")
    void testBadRequest() {
        BadRequestException ex = new BadRequestException("invalid");
        assertThat(ex.getHttpStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(ex.getMessage()).isEqualTo("invalid");
    }

    // ---- ConflictException ----

    @Test
    @DisplayName("ConflictException - Has CONFLICT status")
    void testConflict() {
        ConflictException ex = new ConflictException("conflict");
        assertThat(ex.getHttpStatus()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(ex.getMessage()).isEqualTo("conflict");
    }

    // ---- ForbiddenActionException ----

    @Test
    @DisplayName("ForbiddenActionException - Has FORBIDDEN status")
    void testForbidden() {
        ForbiddenActionException ex = new ForbiddenActionException("nope");
        assertThat(ex.getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(ex.getMessage()).isEqualTo("nope");
    }

    // ---- FileStorageException (inner class of ExpenseClaimServiceImpl) ----

    @Test
    @DisplayName("FileValidationException - Has BAD_REQUEST status")
    void testFileValidationException() {
        in.dicepay.reimbursement.service.ExpenseClaimServiceImpl.FileValidationException ex =
                new in.dicepay.reimbursement.service.ExpenseClaimServiceImpl.FileValidationException("bad file");
        assertThat(ex.getMessage()).isEqualTo("bad file");
        assertThat(ex.getHttpStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
}
