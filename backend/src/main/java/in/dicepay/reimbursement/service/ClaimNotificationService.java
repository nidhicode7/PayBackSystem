package in.dicepay.reimbursement.service;

import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.model.ExpenseClaim;
import in.dicepay.reimbursement.util.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Sends email notifications to employees when their expense claims are
 * reviewed (approved / rejected) by an admin.
 *
 * <p>All methods are {@code @Async} so the HTTP response is never
 * blocked by SMTP latency. Failures are logged but never propagated
 * — the claim review is still valid even if the email fails.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ClaimNotificationService {

    private final EmailService emailService;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final NumberFormat CURRENCY_FMT = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));

    /**
     * Sends an email notification to the claim owner after an admin review.
     *
     * @param claim the reviewed claim (must already have the updated status,
     *              reviewedBy, and adminComment set)
     */
    @Async
    public void sendReviewNotification(ExpenseClaim claim) {
        try {
            if (claim == null || claim.getUser() == null) {
                log.warn("Cannot send review notification — claim or user is null");
                return;
            }
            String employeeEmail = claim.getUser().getEmail();
            String employeeName = claim.getUser().getName();
            ClaimStatus status = claim.getStatus();

            String subject = buildSubject(status, claim.getTitle());
            String htmlBody = buildHtmlBody(employeeName, claim, status);

            emailService.sendHtmlEmail(employeeEmail, subject, htmlBody);

            log.info("Review notification sent — claimId: {}, to: {}, status: {}",
                    claim.getId(), employeeEmail, status);
        } catch (Exception e) {
            log.error("Failed to send review notification for claimId: {}",
                    claim != null ? claim.getId() : "null", e);
        }
    }

    // ── Private helpers ──────────────────────────────────────────────────

    private String buildSubject(ClaimStatus status, String claimTitle) {
        return switch (status) {
            case APPROVED -> "✅ Claim Approved — " + claimTitle;
            case REJECTED -> "❌ Claim Rejected — " + claimTitle;
            default       -> "📋 Claim Updated — " + claimTitle;
        };
    }

    private String buildHtmlBody(String employeeName, ExpenseClaim claim,
                                  ClaimStatus status) {
        String statusColor = status == ClaimStatus.APPROVED ? "#16a34a" : "#dc2626";
        String statusLabel = status == ClaimStatus.APPROVED ? "Approved" : "Rejected";
        String statusEmoji = status == ClaimStatus.APPROVED ? "✅" : "❌";
        String adminName   = claim.getReviewedBy() != null
                ? claim.getReviewedBy().getName() : "Admin";
        String adminComment = claim.getAdminComment() != null
                && !claim.getAdminComment().isBlank()
                ? claim.getAdminComment() : "No comments provided.";
        String formattedAmount = claim.getAmount() != null
                ? CURRENCY_FMT.format(claim.getAmount()) : "N/A";
        String formattedDate   = claim.getExpenseDate() != null
                ? claim.getExpenseDate().format(DATE_FMT) : "N/A";

        return """
                <!DOCTYPE html>
                <html lang="en">
                <head><meta charset="UTF-8"></head>
                <body style="margin:0;padding:0;background:#f4f4f5;font-family:'Segoe UI',Arial,sans-serif;">
                  <table width="100%%" cellpadding="0" cellspacing="0" style="background:#f4f4f5;padding:32px 0;">
                    <tr><td align="center">
                      <table width="560" cellpadding="0" cellspacing="0"
                             style="background:#fff;border-radius:12px;overflow:hidden;box-shadow:0 2px 8px rgba(0,0,0,0.06);">
                        <!-- Header -->
                        <tr>
                          <td style="background:%s;padding:28px 32px;text-align:center;">
                            <span style="font-size:36px;">%s</span>
                            <h1 style="margin:12px 0 0;color:#fff;font-size:22px;font-weight:600;">
                              Expense Claim %s
                            </h1>
                          </td>
                        </tr>
                        <!-- Body -->
                        <tr>
                          <td style="padding:28px 32px;">
                            <p style="margin:0 0 18px;color:#374151;font-size:15px;line-height:1.6;">
                              Hi <strong>%s</strong>,
                            </p>
                            <p style="margin:0 0 24px;color:#374151;font-size:15px;line-height:1.6;">
                              Your expense claim has been <strong style="color:%s">%s</strong> by <strong>%s</strong>.
                            </p>
                            <!-- Claim Details Card -->
                            <table width="100%%" cellpadding="0" cellspacing="0"
                                   style="background:#f9fafb;border:1px solid #e5e7eb;border-radius:8px;margin-bottom:24px;">
                              <tr>
                                <td style="padding:20px;">
                                  <table width="100%%" cellpadding="0" cellspacing="0">
                                    <tr>
                                      <td style="padding:6px 0;color:#6b7280;font-size:13px;width:35%%;">Title</td>
                                      <td style="padding:6px 0;color:#111827;font-size:13px;font-weight:600;">%s</td>
                                    </tr>
                                    <tr>
                                      <td style="padding:6px 0;color:#6b7280;font-size:13px;">Category</td>
                                      <td style="padding:6px 0;color:#111827;font-size:13px;font-weight:600;">%s</td>
                                    </tr>
                                    <tr>
                                      <td style="padding:6px 0;color:#6b7280;font-size:13px;">Amount</td>
                                      <td style="padding:6px 0;color:#111827;font-size:13px;font-weight:600;">%s</td>
                                    </tr>
                                    <tr>
                                      <td style="padding:6px 0;color:#6b7280;font-size:13px;">Expense Date</td>
                                      <td style="padding:6px 0;color:#111827;font-size:13px;font-weight:600;">%s</td>
                                    </tr>
                                  </table>
                                </td>
                              </tr>
                            </table>
                            <!-- Admin Comment -->
                            <div style="background:#fffbeb;border-left:4px solid #f59e0b;padding:14px 16px;border-radius:0 6px 6px 0;margin-bottom:24px;">
                              <p style="margin:0 0 4px;color:#92400e;font-size:12px;font-weight:600;text-transform:uppercase;">
                                Admin Comment
                              </p>
                              <p style="margin:0;color:#78350f;font-size:14px;line-height:1.5;">%s</p>
                            </div>
                            <p style="margin:0;color:#6b7280;font-size:13px;line-height:1.6;">
                              You can view the full details on your dashboard.
                            </p>
                          </td>
                        </tr>
                        <!-- Footer -->
                        <tr>
                          <td style="background:#f9fafb;padding:18px 32px;border-top:1px solid #e5e7eb;text-align:center;">
                            <p style="margin:0;color:#9ca3af;font-size:12px;">
                              Employee Expense Reimbursement System &mdash; DicePay
                            </p>
                          </td>
                        </tr>
                      </table>
                    </td></tr>
                  </table>
                </body>
                </html>
                """.formatted(
                statusColor, statusEmoji, statusLabel,
                employeeName, statusColor, statusLabel.toLowerCase(), adminName,
                claim.getTitle() != null ? claim.getTitle() : "Untitled",
                claim.getExpenseType() != null ? claim.getExpenseType().name() : "N/A",
                formattedAmount,
                formattedDate,
                adminComment
        );
    }
}
