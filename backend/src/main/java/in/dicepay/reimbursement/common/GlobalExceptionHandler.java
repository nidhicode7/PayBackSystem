package in.dicepay.reimbursement.common;

import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Centralised REST exception handler.
 *
 * <p>Every exception that escapes a controller is caught here and converted
 * into a uniform {@link ApiErrorResponse}. Handlers are ordered from most
 * specific to least specific.</p>
 *
 * <h3>Design decisions</h3>
 * <ul>
 *   <li>Each response includes a unique {@code traceId} for log correlation.</li>
 *   <li>Validation errors are returned as a structured list so front-ends can
 *       map them to individual form fields.</li>
 *   <li>{@link BusinessException} subclasses carry their own HTTP status,
 *       eliminating the need for {@code instanceof} chains.</li>
 *   <li>Security exceptions are handled explicitly so that Spring Security's
 *       default HTML error pages are never exposed to API consumers.</li>
 *   <li>The catch-all handler logs the full stack trace but returns only a
 *       safe, opaque message to the client.</li>
 * 
 * </ul>
 * @author Nidhishaa
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // ==================================================================
    // Validation
    // ==================================================================

    /**
     * Bean Validation failures from {@code @Valid} on request bodies.
     * Returns a structured list of per-field errors.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidationException(
            MethodArgumentNotValidException ex) {

        List<ApiErrorResponse.ValidationError> fieldErrors =
                ex.getBindingResult()
                        .getFieldErrors()
                        .stream()
                        .map(this::toValidationError)
                        .collect(Collectors.toList());

        log.warn("Validation failed: {}", fieldErrors);

        return buildResponse(HttpStatus.BAD_REQUEST, "Validation failed", fieldErrors);
    }

    /**
     * Constraint violations from {@code @Validated} on path / query params.
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleConstraintViolation(
            ConstraintViolationException ex) {

        List<ApiErrorResponse.ValidationError> errors =
                ex.getConstraintViolations()
                        .stream()
                        .map(cv -> new ApiErrorResponse.ValidationError(
                                cv.getPropertyPath().toString(),
                                cv.getMessage()))
                        .collect(Collectors.toList());

        log.warn("Constraint violation: {}", errors);

        return buildResponse(HttpStatus.BAD_REQUEST, "Validation failed", errors);
    }

    // ==================================================================
    // Bad requests (malformed input, wrong types, missing params)
    // ==================================================================

    /**
     * Malformed or unreadable JSON body.
     *  @author Nidhishaa
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadableBody(
            HttpMessageNotReadableException ex) {

        log.warn("Malformed request body: {}", ex.getMessage());

        return buildResponse(HttpStatus.BAD_REQUEST,
                "Malformed request body — check JSON syntax and field types", null);
    }

    /**
     * Query / path parameter type mismatch (e.g. string where UUID expected).
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex) {

        String paramName = ex.getName();
        Class<?> requiredType = ex.getRequiredType();
        String expected = requiredType != null
                ? requiredType.getSimpleName()
                : "unknown";

        log.warn("Type mismatch for param '{}': expected {}", paramName, expected);

        return buildResponse(HttpStatus.BAD_REQUEST,
                "Parameter '" + paramName + "' must be of type " + expected, null);
    }

    /**
     * Required request parameter missing.
     *  @author Nidhishaa
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiErrorResponse> handleMissingParam(
            MissingServletRequestParameterException ex) {

        log.warn("Missing required parameter: {}", ex.getParameterName());

        return buildResponse(HttpStatus.BAD_REQUEST,
                "Required parameter '" + ex.getParameterName() + "' is missing", null);
    }

    /**
     * HTTP method not supported on an endpoint.
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodNotSupported(
            HttpRequestMethodNotSupportedException ex) {

        return buildResponse(HttpStatus.METHOD_NOT_ALLOWED,
                "HTTP method '" + ex.getMethod() + "' is not supported for this endpoint", null);
    }

    // ==================================================================
    // File upload errors
    // ==================================================================

    /**
     * Uploaded file exceeds the configured maximum size.
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiErrorResponse> handleMaxUploadSize(
            MaxUploadSizeExceededException ex) {

        log.warn("File upload size exceeded: {}", ex.getMessage());

        return buildResponse(HttpStatus.BAD_REQUEST,
                "File upload exceeds the maximum allowed size. Maximum file size is 5 MB.", null);
    }

    // ==================================================================
    // Domain / business exceptions
    // ==================================================================

    /**
     * Catches any {@link BusinessException} subclass and uses its
     * embedded HTTP status — no instanceof chains needed.
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiErrorResponse> handleBusinessException(BusinessException ex) {

        log.warn("Business rule violation [{}]: {}", ex.getHttpStatus(), ex.getMessage());

        return buildResponse(ex.getHttpStatus(), ex.getMessage(), null);
    }

    /**
     * Legacy / third-party code that throws {@link IllegalArgumentException}.
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiErrorResponse> handleIllegalArgument(IllegalArgumentException ex) {

        log.warn("Illegal argument: {}", ex.getMessage());

        return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage(), null);
    }

    // ==================================================================
    // Security exceptions
    // ==================================================================

    /**
     * Handles authentication failures (invalid / missing credentials).
     * Ensures the API returns JSON instead of Spring Security's default
     * HTML redirect / error page.
     * @author Nidhishaa
     */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiErrorResponse> handleAuthentication(AuthenticationException ex) {

        log.warn("Authentication failure: {}", ex.getMessage());

        return buildResponse(HttpStatus.UNAUTHORIZED,
                "Authentication required — please provide valid credentials", null);
    }

    /**
     * Handles authorisation failures (authenticated but insufficient role).
     * @author Nidhishaa
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiErrorResponse> handleAccessDenied(AccessDeniedException ex) {

        log.warn("Access denied: {}", ex.getMessage());

        return buildResponse(HttpStatus.FORBIDDEN,
                "You do not have permission to perform this action", null);
    }

    // ==================================================================
    // 404 — no handler found
    // ==================================================================

    /**
     * Spring's own "no static resource / handler found" exception.
     * @author Nidhishaa
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNoResource(NoResourceFoundException ex) {

        return buildResponse(HttpStatus.NOT_FOUND,
                "The requested resource was not found", null);
    }

    // ==================================================================
    // Catch-all
    // ==================================================================

    /**
     * Last line of defence. Logs the full exception internally; returns
     * only a safe, opaque message to the client.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(Exception ex) {

        String traceId = UUID.randomUUID().toString();
        log.error("Unexpected error [traceId={}]", traceId, ex);

        ApiErrorResponse body = ApiErrorResponse.builder()
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .error(HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase())
                .message("An unexpected error occurred. Reference: " + traceId)
                .traceId(traceId)
                .timestamp(OffsetDateTime.now())
                .build();

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
    }

    // ==================================================================
    // Helpers
    // ==================================================================

    private ApiErrorResponse.ValidationError toValidationError(FieldError fe) {
        return new ApiErrorResponse.ValidationError(
                fe.getField(),
                fe.getDefaultMessage()
        );
    }

    private ResponseEntity<ApiErrorResponse> buildResponse(
            HttpStatus status,
            String message,
            List<ApiErrorResponse.ValidationError> errors) {

        String traceId = UUID.randomUUID().toString();
        log.info("[traceId={}] Responding with {} — {}", traceId, status.value(), message);

        ApiErrorResponse body = ApiErrorResponse.builder()
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .errors(errors)
                .traceId(traceId)
                .timestamp(OffsetDateTime.now())
                .build();

        return ResponseEntity.status(status).body(body);
    }
}
