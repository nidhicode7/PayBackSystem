package in.dicepay.reimbursement.util;

import in.dicepay.reimbursement.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * Utility for generating OTPs and building OTP email content.
 * Delegates actual email delivery to {@link EmailService}.
 * @author Nidhishaa
 */
@Component
public class OtpUtil {

    private static final Logger log = LoggerFactory.getLogger(OtpUtil.class);
    private static final SecureRandom secureRandom = new SecureRandom();

    private final EmailService emailService;
    private final AppProperties appProperties;

    public OtpUtil(EmailService emailService, AppProperties appProperties) {
        this.emailService = emailService;
        this.appProperties = appProperties;
    }

    /**
     * Generate a 6-digit random OTP
     */
    public String generateOtp() {
        int otp = 100000 + secureRandom.nextInt(900000);
        log.debug("OTP generated (6-digit)");
        return String.valueOf(otp);
    }

    /**
     * Send OTP via email with HTML formatting.
     * Delegates to {@link EmailService} for actual delivery.
     */
    public void sendOtpEmail(String userEmail, String otp, int expirySeconds) {
        if (!appProperties.getOtp().isEnabled()) {
            log.info("OTP email sending is DISABLED in config — OTP generated for {}", userEmail);
            log.debug("OTP value (dev-only): {}", otp);
            return;
        }

        String subject = "🔐 Your Login OTP - Employee Expense Reimbursement System";
        String htmlBody = buildHtmlContent(otp, expirySeconds);

        emailService.sendHtmlEmail(userEmail, subject, htmlBody);
        log.info("OTP email dispatched to: {} (expiry: {}s)", userEmail, expirySeconds);
    }

    /**
     * Build HTML-formatted email content with OTP
     */
    private String buildHtmlContent(String otp, int expirySeconds) {
        return String.format(
            "<!DOCTYPE html>\n" +
            "<html lang=\"en\">\n" +
            "<head>\n" +
            "    <meta charset=\"UTF-8\">\n" +
            "    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n" +
            "    <style>\n" +
            "        body { font-family: Arial, sans-serif; background-color: #f5f5f5; }\n" +
            "        .container { max-width: 600px; margin: 0 auto; background-color: white; padding: 20px; border-radius: 8px; box-shadow: 0 2px 4px rgba(0,0,0,0.1); }\n" +
            "        .header { background: linear-gradient(135deg, #667eea 0%%, #764ba2 100%%); color: white; padding: 20px; border-radius: 8px 8px 0 0; text-align: center; }\n" +
            "        .header h1 { margin: 0; font-size: 24px; }\n" +
            "        .content { padding: 30px 20px; }\n" +
            "        .otp-box { background-color: #f0f4ff; border: 2px solid #667eea; border-radius: 8px; padding: 20px; text-align: center; margin: 20px 0; }\n" +
            "        .otp-code { font-size: 36px; font-weight: bold; color: #667eea; letter-spacing: 4px; font-family: monospace; }\n" +
            "        .timer { background-color: #fff3cd; border: 1px solid #ffc107; border-radius: 8px; padding: 15px; margin: 20px 0; text-align: center; }\n" +
            "        .timer-text { font-size: 16px; color: #856404; }\n" +
            "        .timer-value { font-size: 24px; font-weight: bold; color: #d39e00; }\n" +
            "        .warning { background-color: #f8d7da; border: 1px solid #f5c6cb; border-radius: 8px; padding: 15px; margin: 20px 0; color: #721c24; }\n" +
            "        .footer { background-color: #f8f9fa; padding: 20px; border-radius: 0 0 8px 8px; text-align: center; font-size: 12px; color: #666; }\n" +
            "        .divider { border-bottom: 1px solid #e9ecef; margin: 20px 0; }\n" +
            "    </style>\n" +
            "</head>\n" +
            "<body>\n" +
            "    <div class=\"container\">\n" +
            "        <div class=\"header\">\n" +
            "            <h1>🔐 Login Verification Required</h1>\n" +
            "        </div>\n" +
            "        <div class=\"content\">\n" +
            "            <p>Hello,</p>\n" +
            "            <p>You are attempting to log in to your Employee Expense Reimbursement System account. To complete the login process, please use the One-Time Password (OTP) below:</p>\n" +
            "            <div class=\"otp-box\">\n" +
            "                <p style=\"margin-top: 0; color: #666;\">Your OTP Code</p>\n" +
            "                <div class=\"otp-code\">%s</div>\n" +
            "                <p style=\"margin-bottom: 0; color: #666; font-size: 14px;\">Never share this code with anyone</p>\n" +
            "            </div>\n" +
            "            <div class=\"timer\">\n" +
            "                <div class=\"timer-text\">⏱️ Code Expires In</div>\n" +
            "                <div class=\"timer-value\">%d seconds</div>\n" +
            "            </div>\n" +
            "            <div class=\"divider\"></div>\n" +
            "            <div class=\"warning\">\n" +
            "                <strong>⚠️ Security Warning:</strong>\n" +
            "                <ul style=\"margin: 10px 0; padding-left: 20px;\">\n" +
            "                    <li>Never share this OTP with anyone, including company support staff</li>\n" +
            "                    <li>We will never ask you for this code via email, phone, or message</li>\n" +
            "                    <li>If you did not attempt to log in, please ignore this email</li>\n" +
            "                </ul>\n" +
            "            </div>\n" +
            "            <div class=\"divider\"></div>\n" +
            "            <p style=\"color: #666; font-size: 14px;\">\n" +
            "                <strong>Need Help?</strong><br>\n" +
            "                If you're having trouble logging in, please contact our support team or visit our help center.\n" +
            "            </p>\n" +
            "        </div>\n" +
            "        <div class=\"footer\">\n" +
            "            <p>© 2026 Employee Expense Reimbursement System. All rights reserved.</p>\n" +
            "            <p>This is an automated message. Please do not reply to this email.</p>\n" +
            "        </div>\n" +
            "    </div>\n" +
            "</body>\n" +
            "</html>",
            otp, expirySeconds
        );
    }
}
