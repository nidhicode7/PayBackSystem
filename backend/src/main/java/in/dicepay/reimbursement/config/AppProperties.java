package in.dicepay.reimbursement.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

/**
 * Configuration properties for application-level settings.
 *
 * <p>Bound to the {@code app.*} namespace in {@code application.properties}
 * (excluding {@code app.jwt.*} which has its own class).</p>
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    /** OTP email configuration. */
    private final Otp otp = new Otp();

    /** Receipt storage configuration. */
    private final Receipt receipt = new Receipt();

    /** Expense policy configuration. */
    private final Policy policy = new Policy();

    @Getter
    @Setter
    public static class Otp {
        /** Whether OTP email sending is enabled. */
        private boolean enabled = true;

        /** Display name of the OTP email sender. */
        private String senderName = "Employee Expense System";

        /** Email address used as the "from" address for outgoing mail. */
        private String senderEmail = "";
    }

    @Getter
    @Setter
    public static class Receipt {
        /** Directory for storing receipt files. */
        private String storageDir = "receipts";
    }

    @Getter
    @Setter
    public static class Policy {
        /**
         * Maximum total approved claim amount allowed per employee per calendar month.
         * If an employee's approved claims for the current month already meet or exceed
         * this limit, new claim submissions will be rejected.
         */
        private BigDecimal monthlyClaimLimit = new BigDecimal("50000");
    }
}
