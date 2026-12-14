package in.dicepay.reimbursement.service;

import in.dicepay.reimbursement.common.InvalidCredentialsException;
import in.dicepay.reimbursement.common.ResourceAlreadyExistsException;
import in.dicepay.reimbursement.config.AdminProperties;
import in.dicepay.reimbursement.dto.*;
import in.dicepay.reimbursement.enums.UserRole;
import in.dicepay.reimbursement.model.User;
import in.dicepay.reimbursement.repository.UserRepository;
import in.dicepay.reimbursement.util.JwtUtil;
import in.dicepay.reimbursement.util.OtpUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * @author Nidhishaa
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService Tests")
@SuppressWarnings("null")
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private JwtUtil jwtUtil;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private OtpCacheService otpCacheService;
    @Mock private OtpUtil otpUtil;
    @Mock private AdminProperties adminProperties;

    @InjectMocks private AuthService authService;

    private User testUser;
    private UUID testUserId;

    @BeforeEach
    void setUp() {
        testUserId = UUID.randomUUID();
        testUser = User.builder()
                .id(testUserId).name("Test User").email("test@example.com")
                .passwordHash("hashed-password").role(UserRole.EMPLOYEE).build();
    }

    // ── Register ────────────────────────────────────────────────────

    @Test @DisplayName("Register - Success")
    void testRegister_Success() {
        RegisterRequest req = new RegisterRequest("Test User", "test@example.com", "Password@123");
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("Password@123")).thenReturn("hashed-password");
        when(userRepository.save(any(User.class))).thenReturn(testUser);

        RegisterResponse resp = authService.register(req);

        assertThat(resp).isNotNull();
        assertThat(resp.getMessage()).contains("registered successfully");
        verify(userRepository).save(any(User.class));
    }

    @Test @DisplayName("Register - Duplicate Email")
    void testRegister_DuplicateEmail() {
        RegisterRequest req = new RegisterRequest("Test", "test@example.com", "Password@123");
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(ResourceAlreadyExistsException.class);
        verify(userRepository, never()).save(any(User.class));
    }

    @Test @DisplayName("Register - Email normalization")
    void testRegister_EmailNormalized() {
        RegisterRequest req = new RegisterRequest("Test", " TEST@EXAMPLE.COM ", "Password@123");
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("Password@123")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenReturn(testUser);

        authService.register(req);
        verify(userRepository).findByEmail("test@example.com");
    }

    // ── Login ───────────────────────────────────────────────────────

    @Test @DisplayName("Login - Success")
    void testLogin_Success() {
        LoginRequest req = new LoginRequest("test@example.com", "Password@123");
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("Password@123", "hashed-password")).thenReturn(true);
        when(jwtUtil.generateAccessToken(testUserId, UserRole.EMPLOYEE)).thenReturn("access-token");
        when(jwtUtil.generateRefreshToken(testUserId)).thenReturn("refresh-token");

        AuthResponse resp = authService.login(req);

        assertThat(resp.getToken()).isEqualTo("access-token");
        assertThat(resp.getRefreshToken()).isEqualTo("refresh-token");
        assertThat(resp.getEmail()).isEqualTo("test@example.com");
    }

    @Test @DisplayName("Login - User not found")
    void testLogin_UserNotFound() {
        LoginRequest req = new LoginRequest("missing@example.com", "Password@123");
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test @DisplayName("Login - Wrong password")
    void testLogin_WrongPassword() {
        LoginRequest req = new LoginRequest("test@example.com", "wrong");
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("wrong", "hashed-password")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    // ── Admin Login ─────────────────────────────────────────────────

    @Test @DisplayName("Admin Login - Success")
    void testAdminLogin_Success() {
        User admin = User.builder().id(testUserId).name("Admin").email("admin@example.com")
                .passwordHash("admin-hash").role(UserRole.ADMIN).build();
        LoginRequest req = new LoginRequest("admin@example.com", "adminpass");
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        when(passwordEncoder.matches("adminpass", "admin-hash")).thenReturn(true);
        when(jwtUtil.generateAccessToken(testUserId, UserRole.ADMIN)).thenReturn("admin-access");
        when(jwtUtil.generateRefreshToken(testUserId)).thenReturn("admin-refresh");

        AuthResponse resp = authService.adminLogin(req);

        assertThat(resp.getRole()).isEqualTo("ADMIN");
    }

    @Test @DisplayName("Admin Login - Non-admin user")
    void testAdminLogin_NonAdminUser() {
        LoginRequest req = new LoginRequest("test@example.com", "Password@123");
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));

        assertThatThrownBy(() -> authService.adminLogin(req))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test @DisplayName("Admin Login - Wrong password")
    void testAdminLogin_WrongPassword() {
        User admin = User.builder().id(testUserId).name("Admin").email("admin@example.com")
                .passwordHash("hash").role(UserRole.ADMIN).build();
        LoginRequest req = new LoginRequest("admin@example.com", "wrong");
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        when(passwordEncoder.matches("wrong", "hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.adminLogin(req))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    // ── Refresh Tokens ──────────────────────────────────────────────

    @Test @DisplayName("Refresh - Success for regular user")
    void testRefresh_Success() {
        when(jwtUtil.isValidRefreshToken("refresh-token")).thenReturn(true);
        when(jwtUtil.extractUserId("refresh-token")).thenReturn(testUserId);
        when(adminProperties.getEmail()).thenReturn("admin@system.com");
        when(userRepository.findById(testUserId)).thenReturn(Optional.of(testUser));
        when(jwtUtil.generateAccessToken(testUserId, UserRole.EMPLOYEE)).thenReturn("new-access");
        when(jwtUtil.generateRefreshToken(testUserId)).thenReturn("new-refresh");

        AuthResponse resp = authService.refreshTokens("refresh-token");

        assertThat(resp.getToken()).isEqualTo("new-access");
        assertThat(resp.getRefreshToken()).isEqualTo("new-refresh");
    }

    @Test @DisplayName("Refresh - Invalid token")
    void testRefresh_InvalidToken() {
        when(jwtUtil.isValidRefreshToken("bad-token")).thenReturn(false);

        assertThatThrownBy(() -> authService.refreshTokens("bad-token"))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test @DisplayName("Refresh - User not found")
    void testRefresh_UserNotFound() {
        UUID missingId = UUID.randomUUID();
        when(jwtUtil.isValidRefreshToken("refresh")).thenReturn(true);
        when(jwtUtil.extractUserId("refresh")).thenReturn(missingId);
        when(adminProperties.getEmail()).thenReturn("admin@system.com");
        when(userRepository.findById(missingId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.refreshTokens("refresh"))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test @DisplayName("Refresh - Admin user recognized")
    void testRefresh_AdminUser() {
        String adminEmail = "admin@system.com";
        UUID adminId = UUID.nameUUIDFromBytes(adminEmail.getBytes());
        when(jwtUtil.isValidRefreshToken("admin-refresh")).thenReturn(true);
        when(jwtUtil.extractUserId("admin-refresh")).thenReturn(adminId);
        when(adminProperties.getEmail()).thenReturn(adminEmail);
        when(adminProperties.getName()).thenReturn("System Admin");
        when(jwtUtil.generateAccessToken(adminId, UserRole.ADMIN)).thenReturn("admin-access");
        when(jwtUtil.generateRefreshToken(adminId)).thenReturn("admin-new-refresh");

        AuthResponse resp = authService.refreshTokens("admin-refresh");

        assertThat(resp.getRole()).isEqualTo("ADMIN");
        assertThat(resp.getEmail()).isEqualTo(adminEmail);
        verify(userRepository, never()).findById(any());
    }

    // ── 2FA ─────────────────────────────────────────────────────────

    @Test @DisplayName("Initiate 2FA - Success")
    void testInitiate2FA_Success() {
        LoginRequest req = new LoginRequest("test@example.com", "Password@123");
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("Password@123", "hashed-password")).thenReturn(true);
        when(otpUtil.generateOtp()).thenReturn("123456");

        OtpSentResponse resp = authService.initiateLoginWith2fa(req);

        assertThat(resp.getEmail()).isEqualTo("test@example.com");
        assertThat(resp.getExpirySeconds()).isEqualTo(30);
        verify(otpCacheService).storeOtp("test@example.com", "123456");
        verify(otpUtil).sendOtpEmail("test@example.com", "123456", 30);
    }

    @Test @DisplayName("Initiate 2FA - Invalid password")
    void testInitiate2FA_InvalidPassword() {
        LoginRequest req = new LoginRequest("test@example.com", "wrong");
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("wrong", "hashed-password")).thenReturn(false);

        assertThatThrownBy(() -> authService.initiateLoginWith2fa(req))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test @DisplayName("Initiate Admin 2FA - Success")
    void testInitiateAdmin2FA_Success() {
        User admin = User.builder().id(testUserId).name("Admin").email("admin@example.com")
                .passwordHash("hash").role(UserRole.ADMIN).build();
        LoginRequest req = new LoginRequest("admin@example.com", "pass");
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        when(passwordEncoder.matches("pass", "hash")).thenReturn(true);
        when(otpUtil.generateOtp()).thenReturn("654321");

        OtpSentResponse resp = authService.initiateAdminLoginWith2fa(req);

        assertThat(resp.getEmail()).isEqualTo("admin@example.com");
        verify(otpCacheService).storeOtp("admin@example.com", "654321");
    }

    @Test @DisplayName("Initiate Admin 2FA - Non-admin user")
    void testInitiateAdmin2FA_NonAdmin() {
        LoginRequest req = new LoginRequest("test@example.com", "Password@123");
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));

        assertThatThrownBy(() -> authService.initiateAdminLoginWith2fa(req))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    // ── Verify OTP ──────────────────────────────────────────────────

    @Test @DisplayName("Verify OTP - Success for regular user")
    void testVerifyOtp_Success() {
        OtpVerifyRequest req = OtpVerifyRequest.builder().email("test@example.com").otp("123456").build();
        when(otpCacheService.verifyOtp("test@example.com", "123456")).thenReturn(true);
        when(adminProperties.getEmail()).thenReturn("admin@system.com");
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(jwtUtil.generateAccessToken(testUserId, UserRole.EMPLOYEE)).thenReturn("access");
        when(jwtUtil.generateRefreshToken(testUserId)).thenReturn("refresh");

        AuthResponse resp = authService.verifyOtpAndLogin(req);

        assertThat(resp.getToken()).isEqualTo("access");
        assertThat(resp.getEmail()).isEqualTo("test@example.com");
    }

    @Test @DisplayName("Verify OTP - Invalid OTP")
    void testVerifyOtp_Invalid() {
        OtpVerifyRequest req = OtpVerifyRequest.builder().email("test@example.com").otp("000000").build();
        when(otpCacheService.verifyOtp("test@example.com", "000000")).thenReturn(false);
        when(otpCacheService.getFailedAttempts("test@example.com")).thenReturn(1);

        assertThatThrownBy(() -> authService.verifyOtpAndLogin(req))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test @DisplayName("Verify OTP - Max attempts exceeded")
    void testVerifyOtp_MaxAttempts() {
        OtpVerifyRequest req = OtpVerifyRequest.builder().email("test@example.com").otp("000000").build();
        when(otpCacheService.verifyOtp("test@example.com", "000000")).thenReturn(false);
        when(otpCacheService.getFailedAttempts("test@example.com")).thenReturn(3);

        assertThatThrownBy(() -> authService.verifyOtpAndLogin(req))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessageContaining("Maximum attempts exceeded");
    }

    @Test @DisplayName("Verify OTP - Admin user")
    void testVerifyOtp_AdminUser() {
        String adminEmail = "admin@system.com";
        UUID adminId = UUID.nameUUIDFromBytes(adminEmail.getBytes());
        OtpVerifyRequest req = OtpVerifyRequest.builder().email(adminEmail).otp("123456").build();
        when(otpCacheService.verifyOtp(adminEmail, "123456")).thenReturn(true);
        when(adminProperties.getEmail()).thenReturn(adminEmail);
        when(adminProperties.getName()).thenReturn("System Admin");
        when(jwtUtil.generateAccessToken(adminId, UserRole.ADMIN)).thenReturn("admin-access");
        when(jwtUtil.generateRefreshToken(adminId)).thenReturn("admin-refresh");

        AuthResponse resp = authService.verifyOtpAndLogin(req);

        assertThat(resp.getRole()).isEqualTo("ADMIN");
        assertThat(resp.getEmail()).isEqualTo(adminEmail);
    }

    // ── Register - Race condition ───────────────────────────────────

    @Test @DisplayName("Register - DataIntegrityViolationException race condition")
    void testRegister_RaceCondition() {
        RegisterRequest req = new RegisterRequest("Test", "test@example.com", "Password@123");
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("Password@123")).thenReturn("hashed");
        when(userRepository.save(any(User.class)))
                .thenThrow(new DataIntegrityViolationException("Duplicate key"));

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(ResourceAlreadyExistsException.class)
                .hasMessageContaining("Email already registered");
    }

    // ── Initiate Admin 2FA - Wrong password ────────────────────────

    @Test @DisplayName("Initiate Admin 2FA - Wrong password")
    void testInitiateAdmin2FA_WrongPassword() {
        User adminUser = User.builder().id(testUserId).name("Admin").email("admin@example.com")
                .passwordHash("admin-hash").role(UserRole.ADMIN).build();
        LoginRequest req = new LoginRequest("admin@example.com", "wrong");
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(adminUser));
        when(passwordEncoder.matches("wrong", "admin-hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.initiateAdminLoginWith2fa(req))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    // ── Verify OTP - User not found after verification ─────────────

    @Test @DisplayName("Verify OTP - User not found after successful OTP verification")
    void testVerifyOtp_UserNotFound() {
        OtpVerifyRequest req = OtpVerifyRequest.builder().email("gone@example.com").otp("123456").build();
        when(otpCacheService.verifyOtp("gone@example.com", "123456")).thenReturn(true);
        when(adminProperties.getEmail()).thenReturn("admin@system.com");
        when(userRepository.findByEmail("gone@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.verifyOtpAndLogin(req))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessageContaining("User not found");
    }

    // ── Initiate 2FA - User not found ──────────────────────────────

    @Test @DisplayName("Initiate 2FA - User not found")
    void testInitiate2FA_UserNotFound() {
        LoginRequest req = new LoginRequest("missing@example.com", "pass");
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.initiateLoginWith2fa(req))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test @DisplayName("Initiate Admin 2FA - User not found")
    void testInitiateAdmin2FA_UserNotFound() {
        LoginRequest req = new LoginRequest("missing@example.com", "pass");
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.initiateAdminLoginWith2fa(req))
                .isInstanceOf(InvalidCredentialsException.class);
    }
}
