package in.dicepay.reimbursement.util;

import in.dicepay.reimbursement.config.AppProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * @author Nidhishaa
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("OtpUtil Tests")
class OtpUtilTest {

    @Mock private EmailService emailService;
    @Mock private AppProperties appProperties;
    @Mock private AppProperties.Otp otpProperties;

    @InjectMocks private OtpUtil otpUtil;

    @BeforeEach
    void setUp() {
        lenient().when(appProperties.getOtp()).thenReturn(otpProperties);
    }

    @Test @DisplayName("generateOtp - Returns 6-digit string")
    void testGenerateOtp_SixDigits() {
        String otp = otpUtil.generateOtp();

        assertThat(otp).hasSize(6);
        assertThat(otp).matches("\\d{6}");
    }

    @Test @DisplayName("generateOtp - Returns different values")
    void testGenerateOtp_Uniqueness() {
        // Generate multiple OTPs and verify at least some are different
        java.util.Set<String> otps = new java.util.HashSet<>();
        for (int i = 0; i < 20; i++) {
            otps.add(otpUtil.generateOtp());
        }
        assertThat(otps.size()).isGreaterThan(1);
    }

    @Test @DisplayName("generateOtp - Range is 100000-999999")
    void testGenerateOtp_Range() {
        for (int i = 0; i < 100; i++) {
            int otp = Integer.parseInt(otpUtil.generateOtp());
            assertThat(otp).isBetween(100000, 999999);
        }
    }

    @Test @DisplayName("sendOtpEmail - OTP enabled sends email")
    void testSendOtpEmail_Enabled() {
        when(otpProperties.isEnabled()).thenReturn(true);

        otpUtil.sendOtpEmail("user@test.com", "123456", 300);

        verify(emailService).sendHtmlEmail(
                eq("user@test.com"),
                anyString(),
                anyString());
    }

    @Test @DisplayName("sendOtpEmail - OTP disabled skips email")
    void testSendOtpEmail_Disabled() {
        when(otpProperties.isEnabled()).thenReturn(false);

        otpUtil.sendOtpEmail("user@test.com", "123456", 300);

        verify(emailService, never()).sendHtmlEmail(anyString(), anyString(), anyString());
    }

    @Test @DisplayName("sendOtpEmail - Subject contains OTP keyword")
    void testSendOtpEmail_SubjectContainsOtp() {
        when(otpProperties.isEnabled()).thenReturn(true);

        otpUtil.sendOtpEmail("user@test.com", "654321", 120);

        verify(emailService).sendHtmlEmail(
                eq("user@test.com"),
                contains("OTP"),
                anyString());
    }
}
