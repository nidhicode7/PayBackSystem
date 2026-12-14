package in.dicepay.reimbursement.util;

import in.dicepay.reimbursement.config.AppProperties;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import jakarta.mail.MessagingException;

/**
 * @author Nidhishaa
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("EmailService Tests")
@SuppressWarnings("null")
class EmailServiceTest {

    @Mock private JavaMailSender mailSender;
    @Mock private AppProperties appProperties;
    @Mock private AppProperties.Otp otpProperties;
    @Mock private MimeMessage mimeMessage;

    @InjectMocks private EmailService emailService;

    @BeforeEach
    void setUp() {
        lenient().when(appProperties.getOtp()).thenReturn(otpProperties);
        lenient().when(otpProperties.getSenderEmail()).thenReturn("noreply@test.com");
        lenient().when(otpProperties.getSenderName()).thenReturn("Test System");
    }

    @Test @DisplayName("sendHtmlEmail - Success")
    void testSendHtmlEmail_Success() {
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        emailService.sendHtmlEmail("user@test.com", "Subject", "<h1>Hello</h1>");

        verify(mailSender).send(any(MimeMessage.class));
    }

    @Test @DisplayName("sendHtmlEmail - Null 'to' throws NullPointerException")
    void testSendHtmlEmail_NullTo() {
        assertThatThrownBy(() -> emailService.sendHtmlEmail(null, "Subject", "<h1>Hi</h1>"))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Recipient");
    }

    @Test @DisplayName("sendHtmlEmail - Null subject throws NullPointerException")
    void testSendHtmlEmail_NullSubject() {
        assertThatThrownBy(() -> emailService.sendHtmlEmail("user@test.com", null, "<h1>Hi</h1>"))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Subject");
    }

    @Test @DisplayName("sendHtmlEmail - Null body throws NullPointerException")
    void testSendHtmlEmail_NullBody() {
        assertThatThrownBy(() -> emailService.sendHtmlEmail("user@test.com", "Sub", null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("HTML body");
    }

    @Test @DisplayName("sendHtmlEmail - MessagingException handled gracefully")
    void testSendHtmlEmail_MessagingException() {
        when(mailSender.createMimeMessage()).thenThrow(new RuntimeException("SMTP down"));

        // Should not throw — error is logged
        emailService.sendHtmlEmail("user@test.com", "Subject", "<h1>Hi</h1>");
    }

    @Test @DisplayName("sendHtmlEmailWithAttachment - Success")
    void testSendHtmlEmailWithAttachment_Success() {
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        emailService.sendHtmlEmailWithAttachment(
                "user@test.com", "Report", "<h1>Report</h1>",
                "report.csv", "data".getBytes(), "text/csv");

        verify(mailSender).send(any(MimeMessage.class));
    }

    @Test @DisplayName("sendHtmlEmailWithAttachment - Null attachment name throws")
    void testSendHtmlEmailWithAttachment_NullAttachmentName() {
        assertThatThrownBy(() ->
                emailService.sendHtmlEmailWithAttachment(
                        "user@test.com", "Sub", "<h1>Hi</h1>",
                        null, "data".getBytes(), "text/csv"))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Attachment file name");
    }

    @Test @DisplayName("sendHtmlEmailWithAttachment - Null attachment data throws")
    void testSendHtmlEmailWithAttachment_NullAttachmentData() {
        assertThatThrownBy(() ->
                emailService.sendHtmlEmailWithAttachment(
                        "user@test.com", "Sub", "<h1>Hi</h1>",
                        "file.csv", null, "text/csv"))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Attachment data");
    }

    @Test @DisplayName("sendPlainEmail - Success")
    void testSendPlainEmail_Success() {
        emailService.sendPlainEmail("user@test.com", "Subject", "Plain text body");

        verify(mailSender).send(any(SimpleMailMessage.class));
    }

    @Test @DisplayName("sendPlainEmail - Null 'to' throws NullPointerException")
    void testSendPlainEmail_NullTo() {
        assertThatThrownBy(() -> emailService.sendPlainEmail(null, "Subject", "Body"))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Recipient");
    }

    @Test @DisplayName("sendPlainEmail - Null body throws NullPointerException")
    void testSendPlainEmail_NullBody() {
        assertThatThrownBy(() -> emailService.sendPlainEmail("user@test.com", "Sub", null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("body");
    }

    @Test @DisplayName("sendPlainEmail - Exception handled gracefully")
    void testSendPlainEmail_Exception() {
        doThrow(new RuntimeException("Mail server down"))
                .when(mailSender).send(any(SimpleMailMessage.class));

        // Should not throw — error is logged
        emailService.sendPlainEmail("user@test.com", "Subject", "Body");
    }

    @Test @DisplayName("sendHtmlEmailWithAttachment - Exception handled gracefully")
    void testSendHtmlEmailWithAttachment_Exception() {
        when(mailSender.createMimeMessage()).thenThrow(new RuntimeException("SMTP down"));

        // Should not throw — error is logged
        emailService.sendHtmlEmailWithAttachment(
                "user@test.com", "Report", "<h1>Report</h1>",
                "report.csv", "data".getBytes(), "text/csv");
    }

    @Test @DisplayName("sendHtmlEmailWithAttachment - Null content type throws")
    void testSendHtmlEmailWithAttachment_NullContentType() {
        assertThatThrownBy(() ->
                emailService.sendHtmlEmailWithAttachment(
                        "user@test.com", "Sub", "<h1>Hi</h1>",
                        "file.csv", "data".getBytes(), null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("content type");
    }

    @Test @DisplayName("sendHtmlEmailWithAttachment - Null to throws")
    void testSendHtmlEmailWithAttachment_NullTo() {
        assertThatThrownBy(() ->
                emailService.sendHtmlEmailWithAttachment(
                        null, "Sub", "<h1>Hi</h1>",
                        "file.csv", "data".getBytes(), "text/csv"))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Recipient");
    }

    @Test @DisplayName("sendHtmlEmailWithAttachment - Null subject throws")
    void testSendHtmlEmailWithAttachment_NullSubject() {
        assertThatThrownBy(() ->
                emailService.sendHtmlEmailWithAttachment(
                        "user@test.com", null, "<h1>Hi</h1>",
                        "file.csv", "data".getBytes(), "text/csv"))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Subject");
    }

    @Test @DisplayName("sendHtmlEmailWithAttachment - Null body throws")
    void testSendHtmlEmailWithAttachment_NullBody() {
        assertThatThrownBy(() ->
                emailService.sendHtmlEmailWithAttachment(
                        "user@test.com", "Sub", null,
                        "file.csv", "data".getBytes(), "text/csv"))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("HTML body");
    }

    @Test @DisplayName("sendPlainEmail - Null subject throws NullPointerException")
    void testSendPlainEmail_NullSubject() {
        assertThatThrownBy(() -> emailService.sendPlainEmail("user@test.com", null, "Body"))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Subject");
    }

    @Test @DisplayName("sendHtmlEmail - MessagingException caught gracefully")
    void testSendHtmlEmail_MessagingExceptionCaught() throws Exception {
        // Use a mimeMessage that causes MimeMessageHelper to throw MessagingException
        // when setFrom is called internally
        MimeMessage brokenMime = mock(MimeMessage.class);
        doThrow(new MessagingException("Bad MIME")).when(brokenMime).setFrom(any(jakarta.mail.Address.class));
        when(mailSender.createMimeMessage()).thenReturn(brokenMime);

        // Should not throw — MessagingException is caught and logged
        emailService.sendHtmlEmail("user@test.com", "Subject", "<h1>Hello</h1>");
    }

    @Test @DisplayName("sendHtmlEmailWithAttachment - MessagingException caught gracefully")
    void testSendHtmlEmailWithAttachment_MessagingExceptionCaught() throws Exception {
        MimeMessage brokenMime = mock(MimeMessage.class);
        doThrow(new MessagingException("Bad MIME")).when(brokenMime).setFrom(any(jakarta.mail.Address.class));
        when(mailSender.createMimeMessage()).thenReturn(brokenMime);

        // Should not throw — MessagingException is caught and logged
        emailService.sendHtmlEmailWithAttachment(
                "user@test.com", "Report", "<h1>Report</h1>",
                "report.csv", "data".getBytes(), "text/csv");
    }
}
