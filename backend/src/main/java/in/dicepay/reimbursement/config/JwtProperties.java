package in.dicepay.reimbursement.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for JWT token generation and validation.
 *
 * <p>Bound to the {@code app.jwt.*} namespace in {@code application.properties}.</p>
 * @author Nidhishaa
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {

    /** Base64-encoded HMAC secret key for signing JWTs. */
    private String secret;

    /** Access token validity in milliseconds. Default: 15 minutes. */
    private long accessTokenExpirationMs = 900_000L;

    /** Refresh token validity in milliseconds. Default: 7 days. */
    private long refreshTokenExpirationMs = 604_800_000L;

    /** Cookie name used to store the refresh token. */
    private String refreshTokenCookieName = "refresh_token";

    /** Whether the refresh-token cookie should have the Secure flag. */
    private boolean cookieSecure = false;
}
