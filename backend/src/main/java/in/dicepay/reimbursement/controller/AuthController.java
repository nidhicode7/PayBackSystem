package in.dicepay.reimbursement.controller;

import in.dicepay.reimbursement.config.JwtProperties;
import in.dicepay.reimbursement.dto.*;
import in.dicepay.reimbursement.common.InvalidCredentialsException;
import in.dicepay.reimbursement.util.JwtUtil;
import in.dicepay.reimbursement.service.AuthService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Authentication Controller — implements the two-token pattern.
 *
 * <h3>Token strategy</h3>
 * <ul>
 *   <li><b>Access token</b> (15 min) — returned in the JSON response body.
 *       The front-end stores it <b>in memory only</b> and sends it via
 *       {@code Authorization: Bearer}.</li>
 *   <li><b>Refresh token</b> (7 days) — set as an {@code HttpOnly / SameSite=Strict}
 *       cookie. JavaScript cannot read it. It is sent automatically on
 *       requests to {@code /auth/refresh}.</li>
 * </ul>
 *
 * <h3>Endpoints</h3>
 * <ul>
 *   <li>{@code POST /auth/register}    — Register a new employee</li>
 *   <li>{@code POST /auth/login}       — Employee login → access token + refresh cookie</li>
 *   <li>{@code POST /auth/admin/login} — Admin login → access token + refresh cookie</li>
 *   <li>{@code POST /auth/refresh}     — Exchange refresh cookie → new access token + new cookie</li>
 *   <li>{@code POST /auth/logout}      — Clear the refresh cookie</li>
 * </ul>
 * @author Nidhishaa
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;
    private final JwtUtil jwtUtil;
    private final JwtProperties jwtProperties;

    public AuthController(AuthService authService, JwtUtil jwtUtil, JwtProperties jwtProperties) {
        this.authService = authService;
        this.jwtUtil = jwtUtil;
        this.jwtProperties = jwtProperties;
    }

    // ==================================================================
    // POST /auth/register
    // ==================================================================

    /**
     * Register a new user. No tokens are issued — the user must login afterwards.
     */
    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(@Valid @RequestBody RegisterRequest registerRequest) {
        log.info("POST /auth/register — email: {}", registerRequest.getEmail());

        RegisterResponse response = authService.register(registerRequest);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ==================================================================
    // POST /auth/login
    // ==================================================================

    /**
     * Employee login.
     * <ul>
     *   <li>Access token → response body</li>
     *   <li>Refresh token → HttpOnly cookie</li>
     * </ul>
     */
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest loginRequest,
            HttpServletResponse response) {

        log.info("POST /auth/login — email: {}", loginRequest.getEmail());

        AuthResponse authResponse = authService.login(loginRequest);

        // Set refresh token as HttpOnly cookie
        addRefreshTokenCookie(response, authResponse.getRefreshToken());

        LoginResponse loginResponse = LoginResponse.builder()
                .accessToken(authResponse.getToken())
                .expiresIn(jwtUtil.getAccessTokenExpirationMs() / 1000)
                .userId(authResponse.getUserId().toString())
                .name(authResponse.getName())
                .email(authResponse.getEmail())
                .role(authResponse.getRole())
                .build();

        return ResponseEntity.ok(loginResponse);
    }

    // ==================================================================
    // POST /auth/admin/login
    // ==================================================================

    /**
     * Admin login with hardcoded credentials.
     * Same token strategy: access in body, refresh in cookie.
     */
    @PostMapping("/admin/login")
    public ResponseEntity<LoginResponse> adminLogin(
            @Valid @RequestBody LoginRequest loginRequest,
            HttpServletResponse response) {

        log.info("POST /auth/admin/login — email: {}", loginRequest.getEmail());

        AuthResponse authResponse = authService.adminLogin(loginRequest);

        addRefreshTokenCookie(response, authResponse.getRefreshToken());

        LoginResponse loginResponse = LoginResponse.builder()
                .accessToken(authResponse.getToken())
                .expiresIn(jwtUtil.getAccessTokenExpirationMs() / 1000)
                .userId(authResponse.getUserId().toString())
                .name(authResponse.getName())
                .email(authResponse.getEmail())
                .role(authResponse.getRole())
                .build();

        return ResponseEntity.ok(loginResponse);
    }

    // ==================================================================
    // POST /auth/refresh
    // ==================================================================

    /**
     * Issues a new access token using the refresh token from the HttpOnly cookie.
     *
     * <p>Implements <b>token rotation</b>: the old refresh token is replaced
     * with a new one on every call, limiting the window if a refresh token
     * is compromised.</p>
     */
    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(
            HttpServletRequest request,
            HttpServletResponse response) {

        log.info("POST /auth/refresh");

        // 1. Extract refresh token from the HttpOnly cookie
        String refreshToken = extractRefreshTokenFromCookie(request)
                .orElseThrow(() -> new InvalidCredentialsException(
                        "Refresh token not found. Please log in again."));

        // 2. Delegate to service — validates, looks up user, issues new tokens
        AuthResponse authResponse = authService.refreshTokens(refreshToken);

        // 3. Set the NEW refresh token cookie (rotation)
        addRefreshTokenCookie(response, authResponse.getRefreshToken());

        // 4. Return new access token + user data in body
        LoginResponse loginResponse = LoginResponse.builder()
                .accessToken(authResponse.getToken())
                .expiresIn(jwtUtil.getAccessTokenExpirationMs() / 1000)
                .userId(authResponse.getUserId().toString())
                .name(authResponse.getName())
                .email(authResponse.getEmail())
                .role(authResponse.getRole())
                .build();

        return ResponseEntity.ok(loginResponse);
    }

    // ==================================================================
    // POST /auth/logout
    // ==================================================================

    /**
     * Clears the refresh-token cookie. The access token (in the client's memory)
     * is simply discarded — it will expire naturally within 15 minutes.
     */
    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(HttpServletResponse response) {
        log.info("POST /auth/logout");

        deleteRefreshTokenCookie(response);

        return ResponseEntity.ok(Map.of("message", "Logged out successfully."));
    }

    // ==================================================================
    // 2FA - OTP Endpoints
    // ==================================================================

    /**
     * Step 1: Employee login with 2FA - sends OTP to email.
     * After successful username/password, this endpoint generates and sends an OTP.
     * Client must then call POST /auth/verify-otp with the OTP.
     */
    @PostMapping("/login-2fa")
    public ResponseEntity<OtpSentResponse> login2fa(@Valid @RequestBody LoginRequest loginRequest) {
        log.info("POST /auth/login-2fa — email: {}", loginRequest.getEmail());

        OtpSentResponse otpResponse = authService.initiateLoginWith2fa(loginRequest);

        return ResponseEntity.ok(otpResponse);
    }

    /**
     * Step 1: Admin login with 2FA - sends OTP to email.
     * After successful admin credentials, this endpoint generates and sends an OTP.
     * Client must then call POST /auth/verify-otp with the OTP.
     */
    @PostMapping("/admin/login-2fa")
    public ResponseEntity<OtpSentResponse> adminLogin2fa(@Valid @RequestBody LoginRequest loginRequest) {
        log.info("POST /auth/admin/login-2fa — email: {}", loginRequest.getEmail());

        OtpSentResponse otpResponse = authService.initiateAdminLoginWith2fa(loginRequest);

        return ResponseEntity.ok(otpResponse);
    }

    /**
     * Step 2: Verify OTP and issue tokens.
     * Called after user enters the OTP they received via email.
     * Returns access token and sets refresh token cookie.
     */
    @PostMapping("/verify-otp")
    public ResponseEntity<LoginResponse> verifyOtp(
            @Valid @RequestBody OtpVerifyRequest otpVerifyRequest,
            HttpServletResponse response) {

        log.info("POST /auth/verify-otp — email: {}", otpVerifyRequest.getEmail());

        // Verify OTP and get auth response with tokens
        AuthResponse authResponse = authService.verifyOtpAndLogin(otpVerifyRequest);

        // Set refresh token as HttpOnly cookie
        addRefreshTokenCookie(response, authResponse.getRefreshToken());

        // Return access token in response body
        LoginResponse loginResponse = LoginResponse.builder()
                .accessToken(authResponse.getToken())
                .expiresIn(jwtUtil.getAccessTokenExpirationMs() / 1000)
                .userId(authResponse.getUserId().toString())
                .name(authResponse.getName())
                .email(authResponse.getEmail())
                .role(authResponse.getRole())
                .build();

        return ResponseEntity.ok(loginResponse);
    }

    // ==================================================================
    // Cookie helpers
    // ==================================================================

    /**
     * Sets the refresh token as an HttpOnly / SameSite=Lax cookie.
     * Path is scoped to /api/auth so the cookie is sent on auth endpoints.
     */
    private void addRefreshTokenCookie(HttpServletResponse response, String refreshToken) {
        long maxAgeSec = jwtUtil.getRefreshTokenExpirationMs() / 1000;

        ResponseCookie cookie = ResponseCookie
                .from(Objects.requireNonNull(jwtProperties.getRefreshTokenCookieName(),
                        "Refresh token cookie name must not be null"),
                        Objects.requireNonNull(refreshToken, "Refresh token must not be null"))
                .httpOnly(true)
                .secure(jwtProperties.isCookieSecure())
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAgeSec)
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    /**
     * Clears the refresh token cookie by setting Max-Age to 0.
     */
    private void deleteRefreshTokenCookie(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie
                .from(Objects.requireNonNull(jwtProperties.getRefreshTokenCookieName(),
                        "Refresh token cookie name must not be null"), "")
                .httpOnly(true)
                .secure(jwtProperties.isCookieSecure())
                .sameSite("Lax")
                .path("/")
                .maxAge(0)
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    /**
     * Reads the refresh token from the incoming request cookies.
     */
    private Optional<String> extractRefreshTokenFromCookie(HttpServletRequest request) {
        if (request.getCookies() == null) {
            return Optional.empty();
        }

        return Arrays.stream(request.getCookies())
                .filter(c -> jwtProperties.getRefreshTokenCookieName().equals(c.getName()))
                .map(Cookie::getValue)
                .findFirst();
    }
}
