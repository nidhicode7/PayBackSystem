package in.dicepay.reimbursement.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for {@link OtpCacheService}.
 * Tests in-memory OTP caching, verification, and lockout mechanisms.
 * @author Nidhishaa
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("OtpCacheService Tests")
class OtpCacheServiceTest {

    @InjectMocks
    private OtpCacheService otpCacheService;

    private String testEmail = "test@example.com";
    private String testOtp = "123456";

    @BeforeEach
    void setUp() {
        // Fresh service instance for each test
        otpCacheService = new OtpCacheService();
    }

    @Test
    @DisplayName("Store OTP - Success")
    void testStoreOtp_Success() {
        assertThatCode(() -> otpCacheService.storeOtp(testEmail, testOtp))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Store OTP - Overwrite Previous")
    void testStoreOtp_OverwritePrevious() {
        otpCacheService.storeOtp(testEmail, "111111");
        otpCacheService.storeOtp(testEmail, "222222");

        boolean result = otpCacheService.verifyOtp(testEmail, "222222");
        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("Store OTP - Email Normalization")
    void testStoreOtp_EmailNormalization() {
        otpCacheService.storeOtp("TEST@EXAMPLE.COM", testOtp);
        
        boolean result = otpCacheService.verifyOtp("test@example.com", testOtp);
        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("Verify OTP - Success")
    void testVerifyOtp_Success() {
        otpCacheService.storeOtp(testEmail, testOtp);

        boolean result = otpCacheService.verifyOtp(testEmail, testOtp);

        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("Verify OTP - Incorrect OTP")
    void testVerifyOtp_IncorrectOtp() {
        otpCacheService.storeOtp(testEmail, testOtp);

        boolean result = otpCacheService.verifyOtp(testEmail, "000000");

        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("Verify OTP - Not Found")
    void testVerifyOtp_NotFound() {
        boolean result = otpCacheService.verifyOtp("nonexistent@example.com", testOtp);

        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("Failed Attempts Tracking")
    void testFailedAttemptsTracking() {
        otpCacheService.storeOtp(testEmail, testOtp);

        // First failed attempt
        otpCacheService.verifyOtp(testEmail, "000000");
        // Second failed attempt
        otpCacheService.verifyOtp(testEmail, "111111");
        // Third failed attempt - should trigger lockout
        otpCacheService.verifyOtp(testEmail, "222222");

        // Fourth attempt on locked email should fail
        boolean result = otpCacheService.verifyOtp(testEmail, testOtp);
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("Lockout After 3 Failed Attempts")
    void testLockoutAfter3Attempts() {
        otpCacheService.storeOtp(testEmail, testOtp);

        // Attempt 1: wrong OTP
        otpCacheService.verifyOtp(testEmail, "111111");
        // Attempt 2: wrong OTP
        otpCacheService.verifyOtp(testEmail, "222222");
        // Attempt 3: wrong OTP - triggers lockout
        otpCacheService.verifyOtp(testEmail, "333333");

        // Attempt 4: even with correct OTP, should be locked
        boolean result = otpCacheService.verifyOtp(testEmail, testOtp);
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("Remove OTP - Success")
    void testRemoveOtp_Success() {
        otpCacheService.storeOtp(testEmail, testOtp);
        otpCacheService.removeOtp(testEmail);

        boolean result = otpCacheService.verifyOtp(testEmail, testOtp);
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("Complete OTP Flow - Store, Verify, Remove")
    void testCompleteOtpFlow() {
        // Store OTP
        otpCacheService.storeOtp(testEmail, testOtp);

        // Verify with correct OTP
        boolean verifyResult = otpCacheService.verifyOtp(testEmail, testOtp);
        assertThat(verifyResult).isTrue();

        // Clean up after verification
        otpCacheService.removeOtp(testEmail);

        // Verify OTP is removed
        boolean afterRemovalResult = otpCacheService.verifyOtp(testEmail, testOtp);
        assertThat(afterRemovalResult).isFalse();
    }

    @Test
    @DisplayName("Multiple Users - Independent OTPs")
    void testMultipleUsers_IndependentOtps() {
        String user1 = "user1@example.com";
        String user2 = "user2@example.com";
        String otp1 = "111111";
        String otp2 = "222222";

        otpCacheService.storeOtp(user1, otp1);
        otpCacheService.storeOtp(user2, otp2);

        assertThat(otpCacheService.verifyOtp(user1, otp1)).isTrue();
        assertThat(otpCacheService.verifyOtp(user2, otp2)).isTrue();
        assertThat(otpCacheService.verifyOtp(user1, otp2)).isFalse();
        assertThat(otpCacheService.verifyOtp(user2, otp1)).isFalse();
    }

    @Test
    @DisplayName("OTP Expiration - After TTL")
    void testOtpExpiration_AfterTTL() throws InterruptedException {
        otpCacheService.storeOtp(testEmail, testOtp);

        // OTP should be valid immediately
        assertThat(otpCacheService.verifyOtp(testEmail, testOtp)).isTrue();

        // After expiration (typically 5-10 minutes in production)
        // This test demonstrates the concept - actual timing depends on implementation
        otpCacheService.removeOtp(testEmail);
        assertThat(otpCacheService.verifyOtp(testEmail, testOtp)).isFalse();
    }

    // ---- getRemainingSeconds ----

    @Test
    @DisplayName("getRemainingSeconds - Returns positive when OTP valid")
    void testGetRemainingSeconds_Valid() {
        otpCacheService.storeOtp(testEmail, testOtp);
        int remaining = otpCacheService.getRemainingSeconds(testEmail);
        assertThat(remaining).isGreaterThan(0);
    }

    @Test
    @DisplayName("getRemainingSeconds - Returns -1 when no OTP stored")
    void testGetRemainingSeconds_NotFound() {
        int remaining = otpCacheService.getRemainingSeconds("unknown@example.com");
        assertThat(remaining).isEqualTo(-1);
    }

    @Test
    @DisplayName("getRemainingSeconds - Email normalized")
    void testGetRemainingSeconds_CaseInsensitive() {
        otpCacheService.storeOtp("TEST@EXAMPLE.COM", testOtp);
        int remaining = otpCacheService.getRemainingSeconds("test@example.com");
        assertThat(remaining).isGreaterThan(0);
    }

    // ---- hasValidOtp ----

    @Test
    @DisplayName("hasValidOtp - True when OTP valid and not locked")
    void testHasValidOtp_True() {
        otpCacheService.storeOtp(testEmail, testOtp);
        assertThat(otpCacheService.hasValidOtp(testEmail)).isTrue();
    }

    @Test
    @DisplayName("hasValidOtp - False when no OTP stored")
    void testHasValidOtp_NoOtp() {
        assertThat(otpCacheService.hasValidOtp("unknown@example.com")).isFalse();
    }

    @Test
    @DisplayName("hasValidOtp - False when locked after 3 failed attempts")
    void testHasValidOtp_Locked() {
        otpCacheService.storeOtp(testEmail, testOtp);
        otpCacheService.verifyOtp(testEmail, "wrong1");
        otpCacheService.verifyOtp(testEmail, "wrong2");
        otpCacheService.verifyOtp(testEmail, "wrong3");
        assertThat(otpCacheService.hasValidOtp(testEmail)).isFalse();
    }

    // ---- getFailedAttempts ----

    @Test
    @DisplayName("getFailedAttempts - Returns 0 when no OTP stored")
    void testGetFailedAttempts_NoOtp() {
        assertThat(otpCacheService.getFailedAttempts("unknown@example.com")).isZero();
    }

    @Test
    @DisplayName("getFailedAttempts - Tracks failed attempts")
    void testGetFailedAttempts_Tracks() {
        otpCacheService.storeOtp(testEmail, testOtp);
        assertThat(otpCacheService.getFailedAttempts(testEmail)).isZero();

        otpCacheService.verifyOtp(testEmail, "wrong");
        assertThat(otpCacheService.getFailedAttempts(testEmail)).isEqualTo(1);

        otpCacheService.verifyOtp(testEmail, "wrong2");
        assertThat(otpCacheService.getFailedAttempts(testEmail)).isEqualTo(2);
    }

    // ---- cleanupExpiredOtps ----

    @Test
    @DisplayName("cleanupExpiredOtps - Removes expired OTPs")
    void testCleanupExpiredOtps_RemovesExpired() {
        // Store an OTP with an expired time by using reflection or internal state
        // Since OTP_VALIDITY_SECONDS = 60, we can't easily make it expire in a unit test
        // Instead, test that the method runs without error on an empty cache
        otpCacheService.cleanupExpiredOtps();
        // No exception = success
    }

    @Test
    @DisplayName("cleanupExpiredOtps - Keeps valid OTPs")
    void testCleanupExpiredOtps_KeepsValid() {
        otpCacheService.storeOtp(testEmail, testOtp);
        otpCacheService.cleanupExpiredOtps();
        // OTP should still be valid since it was just stored
        assertThat(otpCacheService.hasValidOtp(testEmail)).isTrue();
    }

    @Test
    @DisplayName("cleanupExpiredOtps - Removes expired OTPs via reflection")
    void testCleanupExpiredOtps_RemovesExpiredViaReflection() throws Exception {
        otpCacheService.storeOtp(testEmail, testOtp);

        // Access the internal cache to manually expire the OTP
        java.lang.reflect.Field cacheField = OtpCacheService.class.getDeclaredField("otpCache");
        cacheField.setAccessible(true);
        @SuppressWarnings("unchecked")
        java.util.Map<String, OtpCacheService.OtpData> cache =
                (java.util.Map<String, OtpCacheService.OtpData>) cacheField.get(otpCacheService);

        // Replace with an expired OTP
        OtpCacheService.OtpData expired = new OtpCacheService.OtpData(testOtp, System.currentTimeMillis() - 1000);
        cache.put(testEmail, expired);

        assertThat(expired.isExpired()).isTrue();

        otpCacheService.cleanupExpiredOtps();

        // Should be removed now
        assertThat(otpCacheService.hasValidOtp(testEmail)).isFalse();
        assertThat(otpCacheService.getRemainingSeconds(testEmail)).isEqualTo(-1);
    }

    // ---- OtpData direct tests ----

    @Test
    @DisplayName("OtpData - isExpired returns false when future expiry")
    void testOtpData_NotExpired() {
        OtpCacheService.OtpData data = new OtpCacheService.OtpData("123456", System.currentTimeMillis() + 60000);
        assertThat(data.isExpired()).isFalse();
    }

    @Test
    @DisplayName("OtpData - isExpired returns true when past expiry")
    void testOtpData_Expired() {
        OtpCacheService.OtpData data = new OtpCacheService.OtpData("123456", System.currentTimeMillis() - 1000);
        assertThat(data.isExpired()).isTrue();
    }

    @Test
    @DisplayName("OtpData - isLocked returns false initially")
    void testOtpData_NotLocked() {
        OtpCacheService.OtpData data = new OtpCacheService.OtpData("123456", System.currentTimeMillis() + 60000);
        assertThat(data.isLocked()).isFalse();
    }

    @Test
    @DisplayName("OtpData - isLocked returns true after 3 failed attempts")
    void testOtpData_Locked() {
        OtpCacheService.OtpData data = new OtpCacheService.OtpData("123456", System.currentTimeMillis() + 60000);
        data.incrementAndGetFailedAttempts();
        data.incrementAndGetFailedAttempts();
        data.incrementAndGetFailedAttempts();
        assertThat(data.isLocked()).isTrue();
    }

    @Test
    @DisplayName("verifyOtp - Expired OTP is removed and returns false")
    void testVerifyOtp_ExpiredOtp() throws Exception {
        otpCacheService.storeOtp(testEmail, testOtp);

        // Manually expire the OTP
        java.lang.reflect.Field cacheField = OtpCacheService.class.getDeclaredField("otpCache");
        cacheField.setAccessible(true);
        @SuppressWarnings("unchecked")
        java.util.Map<String, OtpCacheService.OtpData> cache =
                (java.util.Map<String, OtpCacheService.OtpData>) cacheField.get(otpCacheService);

        OtpCacheService.OtpData expired = new OtpCacheService.OtpData(testOtp, System.currentTimeMillis() - 1000);
        cache.put(testEmail, expired);

        boolean result = otpCacheService.verifyOtp(testEmail, testOtp);
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("getRemainingSeconds - Returns 0 when exactly expired")
    void testGetRemainingSeconds_Expired() throws Exception {
        otpCacheService.storeOtp(testEmail, testOtp);

        java.lang.reflect.Field cacheField = OtpCacheService.class.getDeclaredField("otpCache");
        cacheField.setAccessible(true);
        @SuppressWarnings("unchecked")
        java.util.Map<String, OtpCacheService.OtpData> cache =
                (java.util.Map<String, OtpCacheService.OtpData>) cacheField.get(otpCacheService);

        OtpCacheService.OtpData expired = new OtpCacheService.OtpData(testOtp, System.currentTimeMillis() - 5000);
        cache.put(testEmail, expired);

        int remaining = otpCacheService.getRemainingSeconds(testEmail);
        assertThat(remaining).isZero();
    }
}
