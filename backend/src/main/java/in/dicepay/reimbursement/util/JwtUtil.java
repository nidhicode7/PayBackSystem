package in.dicepay.reimbursement.util;

import in.dicepay.reimbursement.config.JwtProperties;
import in.dicepay.reimbursement.enums.UserRole;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import javax.crypto.SecretKey;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;

/**
 * Enterprise-grade JWT utility for two-token authentication.
 *
 * <h3>Token design</h3>
 * <ul>
 *   <li><b>Access token</b> — short-lived (15 min), carried in
 *       {@code Authorization: Bearer} header. Contains {@code sub} (userId),
 *       {@code role}, and {@code tokenType=ACCESS}.</li>
 *   <li><b>Refresh token</b> — long-lived (7 days), stored in an
 *       {@code HttpOnly / SameSite=Strict} cookie. Contains only
 *       {@code sub} (userId) and {@code tokenType=REFRESH}.</li>
 * </ul>
 *
 * <h3>Security</h3>
 * <ul>
 *   <li>Signing key is decoded once at startup and cached.</li>
 *   <li>Token type claim prevents cross-use (access ↔ refresh).</li>
 *   <li>UserId (UUID) is the subject — not email — so that email changes
 *       don't invalidate tokens and SecurityUtils can resolve the UUID directly.</li>
 * </ul>
 * @author Nidhishaa
 */
@Component
@Slf4j
public class JwtUtil {

    private static final String CLAIM_ROLE = "role";
    private static final String CLAIM_TOKEN_TYPE = "tokenType";
    private static final String TOKEN_TYPE_ACCESS = "ACCESS";
    private static final String TOKEN_TYPE_REFRESH = "REFRESH";

    private final JwtProperties jwtProperties;

    private SecretKey signingKey;

    public JwtUtil(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
    }

    @PostConstruct
    void init() {
        byte[] keyBytes = Base64.getDecoder().decode(jwtProperties.getSecret());
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        log.info("JWT signing key initialised (algorithm: HmacSHA256)");
    }

    // ------------------------------------------------------------------ //
    //  Token generation
    // ------------------------------------------------------------------ //

    /**
     * Generates a short-lived access token containing userId and role.
     *
     * @param userId the user's UUID
     * @param role   the user's role
     * @return signed JWT string
     */
    public String generateAccessToken(UUID userId, UserRole role) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + jwtProperties.getAccessTokenExpirationMs());

        return Jwts.builder()
                .subject(userId.toString())
                .claim(CLAIM_ROLE, role.name())
                .claim(CLAIM_TOKEN_TYPE, TOKEN_TYPE_ACCESS)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * Generates a long-lived refresh token. Carries minimal claims so that
     * role changes take effect on the next access-token issue.
     *
     * @param userId the user's UUID
     * @return signed JWT string
     */
    public String generateRefreshToken(UUID userId) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + jwtProperties.getRefreshTokenExpirationMs());

        return Jwts.builder()
                .subject(userId.toString())
                .claim(CLAIM_TOKEN_TYPE, TOKEN_TYPE_REFRESH)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    // ------------------------------------------------------------------ //
    //  Token validation
    // ------------------------------------------------------------------ //

    /**
     * Validates that the token is a well-formed, non-expired <b>access</b> token.
     */
    public boolean isValidAccessToken(String token) {
        return isValidToken(token, TOKEN_TYPE_ACCESS);
    }

    /**
     * Validates that the token is a well-formed, non-expired <b>refresh</b> token.
     */
    public boolean isValidRefreshToken(String token) {
        return isValidToken(token, TOKEN_TYPE_REFRESH);
    }

    // ------------------------------------------------------------------ //
    //  Claim extraction
    // ------------------------------------------------------------------ //

    /**
     * Extracts the user UUID from the token's {@code sub} claim.
     */
    public UUID extractUserId(String token) {
        Claims claims = parseClaims(token);
        return UUID.fromString(claims.getSubject());
    }

    /**
     * Extracts the user role from the token's {@code role} claim.
     */
    public UserRole extractRole(String token) {
        Claims claims = parseClaims(token);
        return UserRole.valueOf(claims.get(CLAIM_ROLE, String.class));
    }

    /**
     * Returns the configured access-token expiration in milliseconds.
     */
    public long getAccessTokenExpirationMs() {
        return jwtProperties.getAccessTokenExpirationMs();
    }

    /**
     * Returns the configured refresh-token expiration in milliseconds.
     */
    public long getRefreshTokenExpirationMs() {
        return jwtProperties.getRefreshTokenExpirationMs();
    }

    // ------------------------------------------------------------------ //
    //  Internal helpers
    // ------------------------------------------------------------------ //

    private boolean isValidToken(String token, String expectedType) {
        try {
            Claims claims = parseClaims(token);
            String tokenType = claims.get(CLAIM_TOKEN_TYPE, String.class);
            if (!expectedType.equals(tokenType)) {
                log.warn("JWT token type mismatch: expected={}, actual={}", expectedType, tokenType);
                return false;
            }
            return true;
        } catch (ExpiredJwtException ex) {
            log.warn("JWT expired: {}", ex.getMessage());
        } catch (MalformedJwtException ex) {
            log.warn("Malformed JWT: {}", ex.getMessage());
        } catch (io.jsonwebtoken.security.SecurityException ex) {
            log.warn("JWT signature validation failed: {}", ex.getMessage());
        } catch (UnsupportedJwtException ex) {
            log.warn("Unsupported JWT: {}", ex.getMessage());
        } catch (IllegalArgumentException ex) {
            log.warn("JWT claims string is empty or null: {}", ex.getMessage());
        }
        return false;
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
