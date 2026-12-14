package in.dicepay.reimbursement.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import in.dicepay.reimbursement.common.InvalidCredentialsException;
import in.dicepay.reimbursement.common.ResourceAlreadyExistsException;
import in.dicepay.reimbursement.config.JwtProperties;
import in.dicepay.reimbursement.dto.*;
import in.dicepay.reimbursement.enums.UserRole;
import in.dicepay.reimbursement.security.JwtAuthFilter;
import in.dicepay.reimbursement.service.AuthService;
import in.dicepay.reimbursement.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * @author Nidhishaa
 */
@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("AuthController Tests")
@SuppressWarnings("null")
class AuthControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @MockBean private AuthService authService;
    @MockBean private JwtUtil jwtUtil;
    @MockBean private JwtProperties jwtProperties;
    @MockBean private JwtAuthFilter jwtAuthFilter;

    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;
    private AuthResponse authResponse;
    private UUID testUserId;

    @BeforeEach
    void setUp() {
        testUserId = UUID.randomUUID();
        registerRequest = new RegisterRequest("Test User", "test@example.com", "Password@123");
        loginRequest = new LoginRequest("test@example.com", "Password@123");
        authResponse = AuthResponse.builder()
                .token("mock-access-token").refreshToken("mock-refresh-token")
                .email("test@example.com").name("Test User")
                .userId(testUserId).role(UserRole.EMPLOYEE.toString())
                .message("Login successful").build();
        when(jwtUtil.getAccessTokenExpirationMs()).thenReturn(900_000L);
        when(jwtUtil.getRefreshTokenExpirationMs()).thenReturn(604_800_000L);
        when(jwtProperties.getRefreshTokenCookieName()).thenReturn("refresh_token");
        when(jwtProperties.isCookieSecure()).thenReturn(false);
    }

    @Test @DisplayName("Register - Success 201")
    void testRegister_Success() throws Exception {
        RegisterResponse resp = new RegisterResponse("User registered successfully. Please login to continue.");
        when(authService.register(any(RegisterRequest.class))).thenReturn(resp);
        mockMvc.perform(post("/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("User registered successfully. Please login to continue."));
        verify(authService).register(any(RegisterRequest.class));
    }

    @Test @DisplayName("Register - Duplicate Email 409")
    void testRegister_DuplicateEmail() throws Exception {
        when(authService.register(any(RegisterRequest.class)))
                .thenThrow(new ResourceAlreadyExistsException("Email already registered: test@example.com"));
        mockMvc.perform(post("/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isConflict());
    }

    @Test @DisplayName("Register - Validation error for blank name")
    void testRegister_ValidationError() throws Exception {
        RegisterRequest invalid = new RegisterRequest("", "test@example.com", "Password@123");
        mockMvc.perform(post("/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
        verify(authService, never()).register(any());
    }

    @Test @DisplayName("Login - Success")
    void testLogin_Success() throws Exception {
        when(authService.login(any(LoginRequest.class))).thenReturn(authResponse);
        mockMvc.perform(post("/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("mock-access-token"))
                .andExpect(jsonPath("$.userId").value(testUserId.toString()))
                .andExpect(jsonPath("$.role").value("EMPLOYEE"))
                .andExpect(header().exists("Set-Cookie"));
    }

    @Test @DisplayName("Login - Invalid credentials 401")
    void testLogin_InvalidCredentials() throws Exception {
        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new InvalidCredentialsException("Invalid email or password"));
        mockMvc.perform(post("/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isUnauthorized());
    }

    @Test @DisplayName("Admin Login - Success")
    void testAdminLogin_Success() throws Exception {
        AuthResponse admin = AuthResponse.builder()
                .token("admin-token").refreshToken("admin-refresh")
                .email("admin@example.com").name("Admin").userId(testUserId)
                .role(UserRole.ADMIN.toString()).message("Admin login successful").build();
        when(authService.adminLogin(any(LoginRequest.class))).thenReturn(admin);
        mockMvc.perform(post("/auth/admin/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test @DisplayName("Admin Login - Invalid credentials 401")
    void testAdminLogin_InvalidCredentials() throws Exception {
        when(authService.adminLogin(any(LoginRequest.class)))
                .thenThrow(new InvalidCredentialsException("Invalid admin credentials"));
        mockMvc.perform(post("/auth/admin/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isUnauthorized());
    }

    @Test @DisplayName("Refresh - No cookie 401")
    void testRefresh_NoCookie() throws Exception {
        mockMvc.perform(post("/auth/refresh").with(csrf()))
                .andExpect(status().isUnauthorized());
    }

    @Test @DisplayName("Refresh - Valid cookie returns new tokens")
    void testRefresh_Success() throws Exception {
        when(authService.refreshTokens("valid-refresh")).thenReturn(authResponse);
        jakarta.servlet.http.Cookie cookie = new jakarta.servlet.http.Cookie("refresh_token", "valid-refresh");
        mockMvc.perform(post("/auth/refresh").with(csrf()).cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("mock-access-token"));
    }

    @Test @DisplayName("Logout - Clears cookie")
    void testLogout() throws Exception {
        mockMvc.perform(post("/auth/logout").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Logged out successfully."))
                .andExpect(header().exists("Set-Cookie"));
    }

    @Test @DisplayName("Login 2FA - Sends OTP")
    void testLogin2fa_Success() throws Exception {
        OtpSentResponse otp = OtpSentResponse.builder()
                .message("OTP sent").email("test@example.com").expirySeconds(30).maxAttempts(3).build();
        when(authService.initiateLoginWith2fa(any(LoginRequest.class))).thenReturn(otp);
        mockMvc.perform(post("/auth/login-2fa").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("test@example.com"));
    }

    @Test @DisplayName("Admin Login 2FA - Sends OTP")
    void testAdminLogin2fa_Success() throws Exception {
        OtpSentResponse otp = OtpSentResponse.builder()
                .message("OTP sent").email("admin@example.com").expirySeconds(30).maxAttempts(3).build();
        when(authService.initiateAdminLoginWith2fa(any(LoginRequest.class))).thenReturn(otp);
        mockMvc.perform(post("/auth/admin/login-2fa").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin@example.com"));
    }

    @Test @DisplayName("Verify OTP - Success")
    void testVerifyOtp_Success() throws Exception {
        OtpVerifyRequest req = OtpVerifyRequest.builder().email("test@example.com").otp("123456").build();
        when(authService.verifyOtpAndLogin(any(OtpVerifyRequest.class))).thenReturn(authResponse);
        mockMvc.perform(post("/auth/verify-otp").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("mock-access-token"))
                .andExpect(header().exists("Set-Cookie"));
    }

    @Test @DisplayName("Verify OTP - Invalid OTP 401")
    void testVerifyOtp_InvalidOtp() throws Exception {
        OtpVerifyRequest req = OtpVerifyRequest.builder().email("test@example.com").otp("000000").build();
        when(authService.verifyOtpAndLogin(any(OtpVerifyRequest.class)))
                .thenThrow(new InvalidCredentialsException("Invalid OTP"));
        mockMvc.perform(post("/auth/verify-otp").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized());
    }
}
