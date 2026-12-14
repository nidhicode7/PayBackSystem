package in.dicepay.reimbursement.util;

import in.dicepay.reimbursement.config.JwtProperties;
import in.dicepay.reimbursement.enums.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

/**
 * @author Nidhishaa
 */
@DisplayName("JwtUtil Tests")
class JwtUtilTest {

    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        JwtProperties props = new JwtProperties();
        // 256-bit key encoded in Base64
        byte[] keyBytes = new byte[32];
        for (int i = 0; i < 32; i++) keyBytes[i] = (byte) (i + 1);
        props.setSecret(Base64.getEncoder().encodeToString(keyBytes));
        props.setAccessTokenExpirationMs(900000L);   // 15 min
        props.setRefreshTokenExpirationMs(604800000L); // 7 days

        jwtUtil = new JwtUtil(props);
        jwtUtil.init();
    }

    @Test @DisplayName("Generate and validate access token")
    void testGenerateAccessToken() {
        UUID userId = UUID.randomUUID();
        String token = jwtUtil.generateAccessToken(userId, UserRole.EMPLOYEE);

        assertThat(token).isNotBlank();
        assertThat(jwtUtil.isValidAccessToken(token)).isTrue();
        assertThat(jwtUtil.isValidRefreshToken(token)).isFalse();
    }

    @Test @DisplayName("Generate and validate refresh token")
    void testGenerateRefreshToken() {
        UUID userId = UUID.randomUUID();
        String token = jwtUtil.generateRefreshToken(userId);

        assertThat(token).isNotBlank();
        assertThat(jwtUtil.isValidRefreshToken(token)).isTrue();
        assertThat(jwtUtil.isValidAccessToken(token)).isFalse();
    }

    @Test @DisplayName("Extract user ID from access token")
    void testExtractUserId() {
        UUID userId = UUID.randomUUID();
        String token = jwtUtil.generateAccessToken(userId, UserRole.EMPLOYEE);

        assertThat(jwtUtil.extractUserId(token)).isEqualTo(userId);
    }

    @Test @DisplayName("Extract user ID from refresh token")
    void testExtractUserId_RefreshToken() {
        UUID userId = UUID.randomUUID();
        String token = jwtUtil.generateRefreshToken(userId);

        assertThat(jwtUtil.extractUserId(token)).isEqualTo(userId);
    }

    @Test @DisplayName("Extract role from access token")
    void testExtractRole() {
        UUID userId = UUID.randomUUID();
        String token = jwtUtil.generateAccessToken(userId, UserRole.ADMIN);

        assertThat(jwtUtil.extractRole(token)).isEqualTo(UserRole.ADMIN);
    }

    @Test @DisplayName("Extract EMPLOYEE role from access token")
    void testExtractRole_Employee() {
        UUID userId = UUID.randomUUID();
        String token = jwtUtil.generateAccessToken(userId, UserRole.EMPLOYEE);

        assertThat(jwtUtil.extractRole(token)).isEqualTo(UserRole.EMPLOYEE);
    }

    @Test @DisplayName("Invalid token returns false")
    void testIsValidAccessToken_Invalid() {
        assertThat(jwtUtil.isValidAccessToken("totally.invalid.token")).isFalse();
    }

    @Test @DisplayName("Malformed token returns false")
    void testIsValidAccessToken_Malformed() {
        assertThat(jwtUtil.isValidAccessToken("not-even-jwt")).isFalse();
    }

    @Test @DisplayName("Empty token returns false")
    void testIsValidAccessToken_Empty() {
        assertThat(jwtUtil.isValidAccessToken("")).isFalse();
    }

    @Test @DisplayName("Expired access token returns false")
    void testIsValidAccessToken_Expired() {
        JwtProperties props = new JwtProperties();
        byte[] keyBytes = new byte[32];
        for (int i = 0; i < 32; i++) keyBytes[i] = (byte) (i + 1);
        props.setSecret(Base64.getEncoder().encodeToString(keyBytes));
        props.setAccessTokenExpirationMs(-1000L); // Already expired
        props.setRefreshTokenExpirationMs(604800000L);

        JwtUtil expiredJwtUtil = new JwtUtil(props);
        expiredJwtUtil.init();

        UUID userId = UUID.randomUUID();
        String token = expiredJwtUtil.generateAccessToken(userId, UserRole.EMPLOYEE);

        assertThat(expiredJwtUtil.isValidAccessToken(token)).isFalse();
    }

    @Test @DisplayName("Token signed with different key is invalid")
    void testIsValidAccessToken_WrongKey() {
        JwtProperties otherProps = new JwtProperties();
        byte[] otherKeyBytes = new byte[32];
        for (int i = 0; i < 32; i++) otherKeyBytes[i] = (byte) (i + 100);
        otherProps.setSecret(Base64.getEncoder().encodeToString(otherKeyBytes));
        otherProps.setAccessTokenExpirationMs(900000L);
        otherProps.setRefreshTokenExpirationMs(604800000L);

        JwtUtil otherJwtUtil = new JwtUtil(otherProps);
        otherJwtUtil.init();

        String token = otherJwtUtil.generateAccessToken(UUID.randomUUID(), UserRole.EMPLOYEE);

        assertThat(jwtUtil.isValidAccessToken(token)).isFalse();
    }

    @Test @DisplayName("getAccessTokenExpirationMs returns configured value")
    void testGetAccessTokenExpirationMs() {
        assertThat(jwtUtil.getAccessTokenExpirationMs()).isEqualTo(900000L);
    }

    @Test @DisplayName("getRefreshTokenExpirationMs returns configured value")
    void testGetRefreshTokenExpirationMs() {
        assertThat(jwtUtil.getRefreshTokenExpirationMs()).isEqualTo(604800000L);
    }

    @Test @DisplayName("Access token type mismatch with refresh validation")
    void testAccessTokenNotValidAsRefresh() {
        UUID userId = UUID.randomUUID();
        String accessToken = jwtUtil.generateAccessToken(userId, UserRole.EMPLOYEE);

        assertThat(jwtUtil.isValidRefreshToken(accessToken)).isFalse();
    }

    @Test @DisplayName("Refresh token type mismatch with access validation")
    void testRefreshTokenNotValidAsAccess() {
        UUID userId = UUID.randomUUID();
        String refreshToken = jwtUtil.generateRefreshToken(userId);

        assertThat(jwtUtil.isValidAccessToken(refreshToken)).isFalse();
    }
}
