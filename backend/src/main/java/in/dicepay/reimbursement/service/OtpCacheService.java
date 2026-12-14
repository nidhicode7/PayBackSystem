package in.dicepay.reimbursement.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Thread-safe, in-memory cache service for storing OTPs with expiry times.
 * Stores OTP details for users during 2FA verification.
 *
 * <p>Uses {@link ConcurrentHashMap} for thread-safe access and
 * {@link AtomicInteger} for lock-free failed-attempt counting.
 * Expired entries are purged automatically every 60 seconds via
 * {@link #cleanupExpiredOtps()}.
 *
 * @author Nidhishaa
 */
@Service
public class OtpCacheService {

    private static final Logger log = LoggerFactory.getLogger(OtpCacheService.class);

    // Structure: email -> { otp, expiryTime, attempts }
    private final Map<String, OtpData> otpCache = new ConcurrentHashMap<>();

    private static final int OTP_VALIDITY_SECONDS = 60;
    private static final int MAX_ATTEMPTS = 3;

    public static class OtpData {
        public final String otp;
        public final long expiryTime;
        private final AtomicInteger failedAttempts;

        public OtpData(String otp, long expiryTime) {
            this.otp = otp;
            this.expiryTime = expiryTime;
            this.failedAttempts = new AtomicInteger(0);
        }

        public boolean isExpired() {
            return System.currentTimeMillis() > expiryTime;
        }

        public boolean isLocked() {
            return failedAttempts.get() >= MAX_ATTEMPTS;
        }

        public int incrementAndGetFailedAttempts() {
            return failedAttempts.incrementAndGet();
        }

        public int getFailedAttempts() {
            return failedAttempts.get();
        }
    }

    /**
     * Store OTP for a user email with 60-second expiry
     */
    public void storeOtp(String email, String otp) {
        long expiryTime = System.currentTimeMillis() + (OTP_VALIDITY_SECONDS * 1000);
        OtpData otpData = new OtpData(otp, expiryTime);
        otpCache.put(email.toLowerCase(), otpData);
        log.info("OTP stored for email: {} with expiry in {} seconds", email, OTP_VALIDITY_SECONDS);
    }

    /**
     * Verify OTP for a user
     * @return true if OTP is valid and not expired
     */
    public boolean verifyOtp(String email, String providedOtp) {
        String emailKey = email.toLowerCase();

        OtpData otpData = otpCache.get(emailKey);
        if (otpData == null) {
            log.warn("OTP not found for email: {}", email);
            return false;
        }

        // Check if locked due to too many failed attempts
        if (otpData.isLocked()) {
            log.warn("OTP verification locked for email: {} due to max attempts", email);
            return false;
        }

        // Check expiry
        if (otpData.isExpired()) {
            log.warn("OTP expired for email: {}", email);
            removeOtp(email);
            return false;
        }

        // Check OTP value
        if (!otpData.otp.equals(providedOtp)) {
            int attempts = otpData.incrementAndGetFailedAttempts();
            log.warn("Invalid OTP for email: {}. Attempt {}/{}", 
                email, attempts, MAX_ATTEMPTS);
            return false;
        }

        // Success - remove OTP
        removeOtp(email);
        log.info("OTP verified successfully for email: {}", email);
        return true;
    }

    /**
     * Get remaining time in seconds for OTP expiry
     */
    public int getRemainingSeconds(String email) {
        String emailKey = email.toLowerCase();

        OtpData otpData = otpCache.get(emailKey);
        if (otpData == null) {
            return -1;
        }
        long remainingMs = otpData.expiryTime - System.currentTimeMillis();
        return Math.max(0, (int) (remainingMs / 1000));
    }

    /**
     * Remove OTP from cache
     */
    public void removeOtp(String email) {
        otpCache.remove(email.toLowerCase());
        log.info("OTP removed for email: {}", email);
    }

    /**
     * Check if OTP exists and is still valid
     */
    public boolean hasValidOtp(String email) {
        String emailKey = email.toLowerCase();

        OtpData otpData = otpCache.get(emailKey);
        if (otpData == null) {
            return false;
        }
        return !otpData.isExpired() && !otpData.isLocked();
    }

    /**
     * Get failed attempt count
     */
    public int getFailedAttempts(String email) {
        String emailKey = email.toLowerCase();
        OtpData data = otpCache.get(emailKey);
        return data != null ? data.getFailedAttempts() : 0;
    }

    /**
     * Clear all expired OTPs. Runs automatically every 60 seconds.
     */
    @Scheduled(fixedRate = 60_000)
    public void cleanupExpiredOtps() {
        List<String> expiredEmails = new ArrayList<>();
        otpCache.forEach((email, data) -> {
            if (data.isExpired()) {
                expiredEmails.add(email);
            }
        });
        expiredEmails.forEach(otpCache::remove);
        if (!expiredEmails.isEmpty()) {
            log.info("Cleaned up {} expired OTPs", expiredEmails.size());
        }
    }
}
