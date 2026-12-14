package in.dicepay.reimbursement.service;

import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.enums.ExpenseCategory;
import in.dicepay.reimbursement.model.ExpenseClaim;
import in.dicepay.reimbursement.model.User;
import in.dicepay.reimbursement.util.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ClaimNotificationService Tests")
class ClaimNotificationServiceTest {

    @Mock private EmailService emailService;

    @InjectMocks private ClaimNotificationService claimNotificationService;

    private User employee;
    private User adminUser;
    private ExpenseClaim claim;

    @BeforeEach
    void setUp() {
        employee = User.builder()
                .id(UUID.randomUUID())
                .name("John Doe")
                .email("john@test.com")
                .build();
        adminUser = User.builder()
                .id(UUID.randomUUID())
                .name("Admin User")
                .email("admin@test.com")
                .build();
        claim = ExpenseClaim.builder()
                .id(UUID.randomUUID())
                .user(employee)
                .title("Travel Expense")
                .expenseType(ExpenseCategory.TRAVEL)
                .amount(new BigDecimal("5000.00"))
                .expenseDate(LocalDate.now())
                .status(ClaimStatus.APPROVED)
                .reviewedBy(adminUser)
                .adminComment("Looks good")
                .build();
    }

    @Test @DisplayName("Send notification - Approved claim")
    void testSendReviewNotification_Approved() {
        claim.setStatus(ClaimStatus.APPROVED);

        claimNotificationService.sendReviewNotification(claim);

        verify(emailService).sendHtmlEmail(
                eq("john@test.com"),
                contains("Approved"),
                anyString());
    }

    @Test @DisplayName("Send notification - Rejected claim")
    void testSendReviewNotification_Rejected() {
        claim.setStatus(ClaimStatus.REJECTED);

        claimNotificationService.sendReviewNotification(claim);

        verify(emailService).sendHtmlEmail(
                eq("john@test.com"),
                contains("Rejected"),
                anyString());
    }

    @Test @DisplayName("Send notification - Pending claim (default subject)")
    void testSendReviewNotification_Pending() {
        claim.setStatus(ClaimStatus.PENDING);

        claimNotificationService.sendReviewNotification(claim);

        verify(emailService).sendHtmlEmail(
                eq("john@test.com"),
                contains("Updated"),
                anyString());
    }

    @Test @DisplayName("Send notification - No admin comment")
    void testSendReviewNotification_NoAdminComment() {
        claim.setAdminComment(null);

        claimNotificationService.sendReviewNotification(claim);

        verify(emailService).sendHtmlEmail(
                eq("john@test.com"),
                anyString(),
                anyString());
    }

    @Test @DisplayName("Send notification - No reviewed by")
    void testSendReviewNotification_NoReviewedBy() {
        claim.setReviewedBy(null);

        claimNotificationService.sendReviewNotification(claim);

        verify(emailService).sendHtmlEmail(
                eq("john@test.com"),
                anyString(),
                anyString());
    }

    @Test @DisplayName("Send notification - Email service throws exception")
    void testSendReviewNotification_EmailFailure() {
        doThrow(new RuntimeException("SMTP error"))
                .when(emailService).sendHtmlEmail(anyString(), anyString(), anyString());

        // Should not propagate the exception
        claimNotificationService.sendReviewNotification(claim);

        verify(emailService).sendHtmlEmail(anyString(), anyString(), anyString());
    }

    @Test @DisplayName("Send notification - Blank admin comment")
    void testSendReviewNotification_BlankAdminComment() {
        claim.setAdminComment("   ");

        claimNotificationService.sendReviewNotification(claim);

        verify(emailService).sendHtmlEmail(
                eq("john@test.com"),
                anyString(),
                anyString());
    }
}
