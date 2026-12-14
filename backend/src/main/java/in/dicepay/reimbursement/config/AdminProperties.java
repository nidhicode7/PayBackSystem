package in.dicepay.reimbursement.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for the hardcoded admin user.
 *
 * <p>Bound to the {@code admin.*} namespace in {@code application.properties}.</p>
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "admin")
public class AdminProperties {

    /** Email address for the admin user. */
    private String email;

    /** Password for the admin user. */
    private String password;

    /** Display name for the admin user. */
    private String name;
}
