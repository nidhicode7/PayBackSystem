package in.dicepay.reimbursement.util;

import in.dicepay.reimbursement.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.core.io.ByteArrayResource;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import java.util.Objects;

/**
 * General-purpose email utility.
 *
 * <p>Accepts a recipient address, subject and body (plain-text <em>or</em> HTML)
 * and sends the mail via the configured SMTP server.</p>
 * @author Nidhishaa
 */
@Component
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final AppProperties appProperties;

    public EmailService(JavaMailSender mailSender, AppProperties appProperties) {
        this.mailSender = mailSender;
        this.appProperties = appProperties;
    }

    /**
     * Send an HTML-formatted email.
     *
     * @param to      recipient email address
     * @param subject email subject line
     * @param htmlBody HTML content for the email body
     */
    public void sendHtmlEmail(String to, String subject, String htmlBody) {
        Objects.requireNonNull(to, "Recipient email must not be null");
        Objects.requireNonNull(subject, "Subject must not be null");
        Objects.requireNonNull(htmlBody, "HTML body must not be null");

        try {
            log.info("📧 Preparing to send email to: {}", to);

            String senderEmail = Objects.requireNonNull(
                    appProperties.getOtp().getSenderEmail(), "Sender email is not configured");
            String senderName = Objects.requireNonNull(
                    appProperties.getOtp().getSenderName(), "Sender name is not configured");

            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, "utf-8");

            helper.setFrom(senderEmail, senderName);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);

            mailSender.send(mimeMessage);
            log.info("✅ Email sent successfully to: {}", to);

        } catch (MessagingException e) {
            log.error("❌ Failed to send email to: {}. Error: {}", to, e.getMessage(), e);
        } catch (Exception e) {
            log.error("❌ Unexpected error sending email to: {}", to, e);
        }
    }

    /**
     * Send an HTML email with a single attachment.
     *
     * @param to recipient email address
     * @param subject email subject line
     * @param htmlBody HTML content for the email body
     * @param attachmentFileName attachment file name (e.g. report.csv)
     * @param attachmentData attachment bytes
     * @param attachmentContentType MIME type (e.g. text/csv)
     */
    public void sendHtmlEmailWithAttachment(
            String to,
            String subject,
            String htmlBody,
            String attachmentFileName,
            byte[] attachmentData,
            String attachmentContentType) {

        Objects.requireNonNull(to, "Recipient email must not be null");
        Objects.requireNonNull(subject, "Subject must not be null");
        Objects.requireNonNull(htmlBody, "HTML body must not be null");
        Objects.requireNonNull(attachmentFileName, "Attachment file name must not be null");
        Objects.requireNonNull(attachmentData, "Attachment data must not be null");
        Objects.requireNonNull(attachmentContentType, "Attachment content type must not be null");

        try {
            log.info("📧 Preparing to send email with attachment to: {}", to);

            String senderEmail = Objects.requireNonNull(
                    appProperties.getOtp().getSenderEmail(), "Sender email is not configured");
            String senderName = Objects.requireNonNull(
                    appProperties.getOtp().getSenderName(), "Sender name is not configured");

            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "utf-8");

            helper.setFrom(senderEmail, senderName);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            helper.addAttachment(
                    attachmentFileName,
                    new ByteArrayResource(attachmentData),
                    attachmentContentType);

            mailSender.send(mimeMessage);
            log.info("✅ Email with attachment sent successfully to: {}", to);

        } catch (MessagingException e) {
            log.error("❌ Failed to send email with attachment to: {}. Error: {}", to, e.getMessage(), e);
        } catch (Exception e) {
            log.error("❌ Unexpected error sending email with attachment to: {}", to, e);
        }
    }

    /**
     * Send a plain-text email.
     *
     * @param to      recipient email address
     * @param subject email subject line
     * @param body    plain-text content for the email body
     */
    public void sendPlainEmail(String to, String subject, String body) {
        Objects.requireNonNull(to, "Recipient email must not be null");
        Objects.requireNonNull(subject, "Subject must not be null");
        Objects.requireNonNull(body, "Email body must not be null");

        try {
            log.info("📧 Preparing to send plain email to: {}", to);

            String senderEmail = Objects.requireNonNull(
                    appProperties.getOtp().getSenderEmail(), "Sender email is not configured");

            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(senderEmail);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);

            mailSender.send(message);
            log.info("✅ Plain email sent successfully to: {}", to);

        } catch (Exception e) {
            log.error("❌ Failed to send plain email to: {}", to, e);
        }
    }
}
