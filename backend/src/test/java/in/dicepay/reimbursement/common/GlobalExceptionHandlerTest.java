package in.dicepay.reimbursement.common;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisplayName("GlobalExceptionHandler Tests")
@SuppressWarnings({ "null", "rawtypes", "unchecked" })
class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
    }

    @Test @DisplayName("handleValidationException - Returns 400 with field errors")
    void testHandleValidationException() {
        BindingResult bindingResult = mock(BindingResult.class);
        FieldError fieldError = new FieldError("request", "email", "Email is required");
        when(bindingResult.getFieldErrors()).thenReturn(List.of(fieldError));

        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(null, bindingResult);

        ResponseEntity<ApiErrorResponse> response = handler.handleValidationException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Validation failed");
        assertThat(response.getBody().getErrors()).hasSize(1);
        assertThat(response.getBody().getErrors().get(0).getField()).isEqualTo("email");
        assertThat(response.getBody().getErrors().get(0).getMessage()).isEqualTo("Email is required");
    }

    @Test @DisplayName("handleConstraintViolation - Returns 400 with violations")
    void testHandleConstraintViolation() {
        ConstraintViolation<?> violation = mock(ConstraintViolation.class);
        Path path = mock(Path.class);
        when(path.toString()).thenReturn("amount");
        when(violation.getPropertyPath()).thenReturn(path);
        when(violation.getMessage()).thenReturn("must be positive");

        Set<ConstraintViolation<?>> violations = new HashSet<>();
        violations.add(violation);

        ConstraintViolationException ex = new ConstraintViolationException(violations);

        ResponseEntity<ApiErrorResponse> response = handler.handleConstraintViolation(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().getErrors()).hasSize(1);
    }

    @Test @DisplayName("handleUnreadableBody - Returns 400")
    void testHandleUnreadableBody() {
        HttpMessageNotReadableException ex = new HttpMessageNotReadableException("bad json", (org.springframework.http.HttpInputMessage) null);

        ResponseEntity<ApiErrorResponse> response = handler.handleUnreadableBody(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().getMessage()).contains("Malformed request body");
    }

    @Test @DisplayName("handleTypeMismatch - Returns 400 with param name")
    void testHandleTypeMismatch() {
        MethodArgumentTypeMismatchException ex = mock(MethodArgumentTypeMismatchException.class);
        when(ex.getName()).thenReturn("claimId");
        when(ex.getRequiredType()).thenReturn((Class) java.util.UUID.class);

        ResponseEntity<ApiErrorResponse> response = handler.handleTypeMismatch(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().getMessage()).contains("claimId");
        assertThat(response.getBody().getMessage()).contains("UUID");
    }

    @Test @DisplayName("handleTypeMismatch - Null required type")
    void testHandleTypeMismatch_NullType() {
        MethodArgumentTypeMismatchException ex = mock(MethodArgumentTypeMismatchException.class);
        when(ex.getName()).thenReturn("param");
        when(ex.getRequiredType()).thenReturn(null);

        ResponseEntity<ApiErrorResponse> response = handler.handleTypeMismatch(ex);

        assertThat(response.getBody().getMessage()).contains("unknown");
    }

    @Test @DisplayName("handleMissingParam - Returns 400")
    void testHandleMissingParam() {
        MissingServletRequestParameterException ex =
                new MissingServletRequestParameterException("status", "String");

        ResponseEntity<ApiErrorResponse> response = handler.handleMissingParam(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().getMessage()).contains("status");
    }

    @Test @DisplayName("handleMethodNotSupported - Returns 405")
    void testHandleMethodNotSupported() {
        HttpRequestMethodNotSupportedException ex =
                new HttpRequestMethodNotSupportedException("DELETE");

        ResponseEntity<ApiErrorResponse> response = handler.handleMethodNotSupported(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(response.getBody().getMessage()).contains("DELETE");
    }

    @Test @DisplayName("handleMaxUploadSize - Returns 400")
    void testHandleMaxUploadSize() {
        MaxUploadSizeExceededException ex = new MaxUploadSizeExceededException(5242880);

        ResponseEntity<ApiErrorResponse> response = handler.handleMaxUploadSize(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().getMessage()).contains("maximum");
    }

    @Test @DisplayName("handleBusinessException - Returns exception's HTTP status")
    void testHandleBusinessException() {
        ResourceNotFoundException ex = new ResourceNotFoundException("User", "123");

        ResponseEntity<ApiErrorResponse> response = handler.handleBusinessException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().getMessage()).contains("User");
    }

    @Test @DisplayName("handleBusinessException - InvalidCredentials returns 401")
    void testHandleBusinessException_InvalidCredentials() {
        InvalidCredentialsException ex = new InvalidCredentialsException("Bad creds");

        ResponseEntity<ApiErrorResponse> response = handler.handleBusinessException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test @DisplayName("handleBusinessException - ResourceAlreadyExists returns 409")
    void testHandleBusinessException_ResourceAlreadyExists() {
        ResourceAlreadyExistsException ex = new ResourceAlreadyExistsException("Email already exists");

        ResponseEntity<ApiErrorResponse> response = handler.handleBusinessException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test @DisplayName("handleBusinessException - ForbiddenAction returns 403")
    void testHandleBusinessException_ForbiddenAction() {
        ForbiddenActionException ex = new ForbiddenActionException("Not allowed");

        ResponseEntity<ApiErrorResponse> response = handler.handleBusinessException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test @DisplayName("handleBusinessException - BadRequest returns 400")
    void testHandleBusinessException_BadRequest() {
        BadRequestException ex = new BadRequestException("Invalid input");

        ResponseEntity<ApiErrorResponse> response = handler.handleBusinessException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test @DisplayName("handleIllegalArgument - Returns 400")
    void testHandleIllegalArgument() {
        IllegalArgumentException ex = new IllegalArgumentException("Invalid value");

        ResponseEntity<ApiErrorResponse> response = handler.handleIllegalArgument(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().getMessage()).isEqualTo("Invalid value");
    }

    @Test @DisplayName("handleAuthentication - Returns 401")
    void testHandleAuthentication() {
        BadCredentialsException ex = new BadCredentialsException("Invalid password");

        ResponseEntity<ApiErrorResponse> response = handler.handleAuthentication(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody().getMessage()).contains("Authentication required");
    }

    @Test @DisplayName("handleAccessDenied - Returns 403")
    void testHandleAccessDenied() {
        AccessDeniedException ex = new AccessDeniedException("No permission");

        ResponseEntity<ApiErrorResponse> response = handler.handleAccessDenied(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody().getMessage()).contains("permission");
    }

    @Test @DisplayName("handleNoResource - Returns 404")
    void testHandleNoResource() throws Exception {
        NoResourceFoundException ex = new NoResourceFoundException(
                org.springframework.http.HttpMethod.GET, "/api/nonexistent");

        ResponseEntity<ApiErrorResponse> response = handler.handleNoResource(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().getMessage()).contains("not found");
    }

    @Test @DisplayName("handleUnexpected - Returns 500 with traceId")
    void testHandleUnexpected() {
        Exception ex = new RuntimeException("Unexpected failure");

        ResponseEntity<ApiErrorResponse> response = handler.handleUnexpected(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().getTraceId()).isNotBlank();
        assertThat(response.getBody().getMessage()).contains("unexpected error");
    }

    @Test @DisplayName("All responses include traceId and timestamp")
    void testResponseIncludesTraceIdAndTimestamp() {
        IllegalArgumentException ex = new IllegalArgumentException("test");

        ResponseEntity<ApiErrorResponse> response = handler.handleIllegalArgument(ex);

        assertThat(response.getBody().getTraceId()).isNotBlank();
        assertThat(response.getBody().getTimestamp()).isNotNull();
    }
}
