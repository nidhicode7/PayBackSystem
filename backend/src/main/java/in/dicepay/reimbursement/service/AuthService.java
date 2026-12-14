package in.dicepay.reimbursement.service;

import in.dicepay.reimbursement.config.AdminProperties;
import in.dicepay.reimbursement.dto.*;
import in.dicepay.reimbursement.common.InvalidCredentialsException;
import in.dicepay.reimbursement.common.ResourceAlreadyExistsException;
import in.dicepay.reimbursement.enums.UserRole;
import in.dicepay.reimbursement.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import in.dicepay.reimbursement.repository.UserRepository;
import in.dicepay.reimbursement.util.JwtUtil;
import in.dicepay.reimbursement.util.OtpUtil;

import java.util.UUID;

/**
 * Authentication service for user registration and login.
 *
 * <h3>Two-token strategy</h3>
 * <ul>
 *   <li>{@code login()} and {@code adminLogin()} return an {@link AuthResponse}
 *       containing <b>both</b> the access token and refresh token. The controller
 *       is responsible for putting the access token in the body and the refresh
 *       token in an HttpOnly cookie.</li>
 *   <li>{@code refreshTokens()} validates a refresh token and issues a fresh
 *       pair of tokens (token rotation).</li>
 * </ul>
 * @author Nidhishaa
 */
@Service
@SuppressWarnings("null")
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;
    private final OtpCacheService otpCacheService;
    private final OtpUtil otpUtil;
    private final AdminProperties adminProperties;

    public AuthService(UserRepository userRepository, JwtUtil jwtUtil, PasswordEncoder passwordEncoder,
                       OtpCacheService otpCacheService, OtpUtil otpUtil, AdminProperties adminProperties) {
        this.userRepository = userRepository;
        this.jwtUtil = jwtUtil;
        this.passwordEncoder = passwordEncoder;
        this.otpCacheService = otpCacheService;
        this.otpUtil = otpUtil;
        this.adminProperties = adminProperties;
    }

    /**
     * Registers a new user with EMPLOYEE role.
     *
     * <p>The method is transactional to make the check-then-insert atomic.
     * A concurrent duplicate is still caught by the DB unique constraint
     * and translated to a clean 409 response.</p>
     */
    @Transactional
    public RegisterResponse register(RegisterRequest registerRequest) {
        // Normalise email — trim whitespace and lower-case
        String email = registerRequest.getEmail().trim().toLowerCase();
        log.info("Processing user registration for email: {}", email);

        if (userRepository.findByEmail(email).isPresent()) {
            log.warn("Registration failed: Email already registered - {}", email);
            throw new ResourceAlreadyExistsException(
                    "Email already registered: " + email
            );
        }

        String encodedPassword = passwordEncoder.encode(registerRequest.getPassword());

        User newUser = User.builder()
                .name(registerRequest.getName().trim())
                .email(email)
                .passwordHash(encodedPassword)
                .role(UserRole.EMPLOYEE)
                .build();

        try {
            User savedUser = userRepository.save(newUser);
            log.info("User registered successfully with email: {}", savedUser.getEmail());
        } catch (DataIntegrityViolationException ex) {
            log.warn("Registration race condition — duplicate email: {}", email);
            throw new ResourceAlreadyExistsException(
                    "Email already registered: " + email
            );
        }

        return new RegisterResponse("User registered successfully. Please login to continue.");
    }

    /**
     * Authenticates a user and generates both access + refresh tokens.
     *
     * @return AuthResponse containing both tokens and user info
     */
    public AuthResponse login(LoginRequest loginRequest) {
        String email = loginRequest.getEmail().trim().toLowerCase();
        log.info("Processing user login for email: {}", email);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> {
                    log.warn("Login failed: User not found - {}", email);
                    return new InvalidCredentialsException("Invalid email or password");
                });

        if (!passwordEncoder.matches(loginRequest.getPassword(), user.getPasswordHash())) {
            log.warn("Login failed: Invalid password for email - {}", email);
            throw new InvalidCredentialsException("Invalid email or password");
        }

        // Generate BOTH tokens — userId (UUID) is the subject
        String accessToken = jwtUtil.generateAccessToken(user.getId(), user.getRole());
        String refreshToken = jwtUtil.generateRefreshToken(user.getId());

        log.info("User logged in successfully: {}", user.getEmail());

        return AuthResponse.builder()
                .token(accessToken)
                .refreshToken(refreshToken)
                .email(user.getEmail())
                .name(user.getName())
                .userId(user.getId())
                .role(user.getRole().toString())
                .message("Login successful")
                .build();
    }

    /**
     * Authenticates admin with hardcoded credentials and generates both tokens.
     */
    public AuthResponse adminLogin(LoginRequest loginRequest) {
        String email = loginRequest.getEmail().trim().toLowerCase();
        log.info("Processing admin login for email: {}", email);

        User admin = userRepository.findByEmail(email)
                .filter(u -> u.getRole() == UserRole.ADMIN)
                .orElseThrow(() -> {
                    log.warn("Admin login failed: Admin not found - {}", email);
                    return new InvalidCredentialsException("Invalid admin credentials");
                });

        if (!passwordEncoder.matches(loginRequest.getPassword(), admin.getPasswordHash())) {
            log.warn("Admin login failed: Invalid password - {}", email);
            throw new InvalidCredentialsException("Invalid admin credentials");
        }

        String accessToken = jwtUtil.generateAccessToken(admin.getId(), UserRole.ADMIN);
        String refreshToken = jwtUtil.generateRefreshToken(admin.getId());

        log.info("Admin logged in successfully: {}", admin.getEmail());

        return AuthResponse.builder()
                .token(accessToken)
                .refreshToken(refreshToken)
                .email(admin.getEmail())
                .name(admin.getName())
                .userId(admin.getId())
                .role(UserRole.ADMIN.toString())
                .message("Admin login successful")
                .build();
    }

    /**
     * Validates a refresh token and issues a new access + refresh token pair.
     * This implements <b>token rotation</b> — each refresh token is single-use.
     *
     * @param refreshToken the refresh token from the HttpOnly cookie
     * @return AuthResponse with new tokens and user info
     */
    public AuthResponse refreshTokens(String refreshToken) {
        log.info("Processing token refresh");

        // 1. Validate the refresh token
        if (!jwtUtil.isValidRefreshToken(refreshToken)) {
            throw new InvalidCredentialsException("Refresh token is invalid or expired. Please log in again.");
        }

        // 2. Extract userId
        UUID userId = jwtUtil.extractUserId(refreshToken);

        // 3. Check if it might be the hardcoded admin
        UUID adminId = UUID.nameUUIDFromBytes(adminProperties.getEmail().getBytes());
        if (userId.equals(adminId)) {
            String newAccessToken = jwtUtil.generateAccessToken(adminId, UserRole.ADMIN);
            String newRefreshToken = jwtUtil.generateRefreshToken(adminId);

            return AuthResponse.builder()
                    .token(newAccessToken)
                    .refreshToken(newRefreshToken)
                    .email(adminProperties.getEmail())
                    .name(adminProperties.getName())
                    .userId(adminId)
                    .role(UserRole.ADMIN.toString())
                    .message("Token refreshed successfully")
                    .build();
        }

        // 4. Look up the user — verify they still exist
        User user = userRepository.findById(userId)
                .orElseThrow(() -> {
                    log.warn("Token refresh failed: User not found - {}", userId);
                    return new InvalidCredentialsException("User account not found. Please log in again.");
                });

        // 5. Issue new token pair (rotation)
        String newAccessToken = jwtUtil.generateAccessToken(user.getId(), user.getRole());
        String newRefreshToken = jwtUtil.generateRefreshToken(user.getId());

        log.info("Tokens refreshed for user: {}", user.getEmail());

        return AuthResponse.builder()
                .token(newAccessToken)
                .refreshToken(newRefreshToken)
                .email(user.getEmail())
                .name(user.getName())
                .userId(user.getId())
                .role(user.getRole().toString())
                .message("Token refreshed successfully")
                .build();
    }

    // ==================================================================
    // 2FA - OTP Methods
    // ==================================================================

    /**
     * Initiate login with 2FA: validate credentials and send OTP.
     * Called after successful email/password verification.
     */
    public OtpSentResponse initiateLoginWith2fa(LoginRequest loginRequest) {
        String email = loginRequest.getEmail().trim().toLowerCase();
        log.info("Initiating 2FA login for email: {}", email);

        // Verify credentials first
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> {
                    log.warn("2FA login failed: User not found - {}", email);
                    return new InvalidCredentialsException("Invalid email or password");
                });

        if (!passwordEncoder.matches(loginRequest.getPassword(), user.getPasswordHash())) {
            log.warn("2FA login failed: Invalid password for email - {}", email);
            throw new InvalidCredentialsException("Invalid email or password");
        }

        // Generate OTP
        String otp = otpUtil.generateOtp();
        otpCacheService.storeOtp(email, otp);

        // Send OTP via email
        otpUtil.sendOtpEmail(email, otp, 30);

        log.info("OTP sent for 2FA login to email: {}", email);

        return OtpSentResponse.builder()
                .message("OTP sent to your email. Please enter it to complete login.")
                .email(email)
                .expirySeconds(30)
                .maxAttempts(3)
                .build();
    }

    /**
     * Initiate admin login with 2FA: validate credentials and send OTP.
     */
    public OtpSentResponse initiateAdminLoginWith2fa(LoginRequest loginRequest) {
        String email = loginRequest.getEmail().trim().toLowerCase();
        log.info("Initiating admin 2FA login for email: {}", email);

        // Verify admin credentials from DB
        User admin = userRepository.findByEmail(email)
                .filter(u -> u.getRole() == UserRole.ADMIN)
                .orElseThrow(() -> {
                    log.warn("Admin 2FA login failed: Admin not found - {}", email);
                    return new InvalidCredentialsException("Invalid admin credentials");
                });

        if (!passwordEncoder.matches(loginRequest.getPassword(), admin.getPasswordHash())) {
            log.warn("Admin 2FA login failed: Invalid password - {}", email);
            throw new InvalidCredentialsException("Invalid admin credentials");
        }

        // Generate OTP
        String otp = otpUtil.generateOtp();
        otpCacheService.storeOtp(email, otp);

        // Send OTP via email
        otpUtil.sendOtpEmail(email, otp, 30);

        log.info("OTP sent for admin 2FA login to email: {}", email);

        return OtpSentResponse.builder()
                .message("OTP sent to your admin email. Please enter it to complete login.")
                .email(email)
                .expirySeconds(30)
                .maxAttempts(3)
                .build();
    }

    /**
     * Verify OTP and issue access + refresh tokens.
     */
    public AuthResponse verifyOtpAndLogin(OtpVerifyRequest otpVerifyRequest) {
        String email = otpVerifyRequest.getEmail().trim().toLowerCase();
        String otp = otpVerifyRequest.getOtp().trim();

        log.info("Verifying OTP for email: {}", email);

        // Verify OTP from cache
        if (!otpCacheService.verifyOtp(email, otp)) {
            int failedAttempts = otpCacheService.getFailedAttempts(email);
            int remaining = 3 - failedAttempts;

            log.warn("OTP verification failed for email: {} - Remaining attempts: {}", email, remaining);
            throw new InvalidCredentialsException(
                    remaining > 0 ?
                    String.format("Invalid OTP. %d attempt(s) remaining.", remaining) :
                    "OTP verification failed. Maximum attempts exceeded. Please login again."
            );
        }

        // Check if it's admin login
        UUID adminId = UUID.nameUUIDFromBytes(adminProperties.getEmail().getBytes());
        if (adminProperties.getEmail().equals(email)) {
            log.info("Admin OTP verified, issuing tokens for: {}", email);
            String accessToken = jwtUtil.generateAccessToken(adminId, UserRole.ADMIN);
            String refreshToken = jwtUtil.generateRefreshToken(adminId);

            return AuthResponse.builder()
                    .token(accessToken)
                    .refreshToken(refreshToken)
                    .email(adminProperties.getEmail())
                    .name(adminProperties.getName())
                    .userId(adminId)
                    .role(UserRole.ADMIN.toString())
                    .message("Admin login successful")
                    .build();
        }

        // Regular user login
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> {
                    log.warn("OTP verified but user not found: {}", email);
                    return new InvalidCredentialsException("User not found");
                });

        log.info("OTP verified, issuing tokens for: {}", email);
        String accessToken = jwtUtil.generateAccessToken(user.getId(), user.getRole());
        String refreshToken = jwtUtil.generateRefreshToken(user.getId());

        return AuthResponse.builder()
                .token(accessToken)
                .refreshToken(refreshToken)
                .email(user.getEmail())
                .name(user.getName())
                .userId(user.getId())
                .role(user.getRole().toString())
                .message("Login successful")
                .build();
    }

}
