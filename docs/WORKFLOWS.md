# Workflow Documentation

This document describes all business workflows and functional flows in the **DicePay — Employee Expense Reimbursement System**. Each flow includes step-by-step descriptions aligned with the implementation.

---

## Table of Contents

1. [Authentication Workflows](#1-authentication-workflows)
2. [Expense Claim Workflows](#2-expense-claim-workflows)
3. [Admin Review Workflows](#3-admin-review-workflows)
4. [Conversation / Messaging Workflows](#4-conversation--messaging-workflows)
5. [Reporting & Analytics Workflows](#5-reporting--analytics-workflows)
6. [Error Handling Workflow](#6-error-handling-workflow)

---

## 1. Authentication Workflows

### 1.1 Employee Registration

1. Employee submits name, email, and password via `POST /api/auth/register`.
2. System checks if email already exists in the database.
   - If duplicate → `409 Conflict` (ResourceAlreadyExistsException).
3. Password is hashed using BCrypt encoder.
4. User is created with role `EMPLOYEE` and saved to the `users` table.
5. JWT access token (15 min) and refresh token (7 days) are generated.
6. Response returns access token in body; refresh token is set as an `HttpOnly` secure cookie.

### 1.2 Standard Login (without 2FA)

1. User submits email and password via `POST /api/auth/login` (employee) or `POST /api/auth/admin/login` (admin).
2. System retrieves user by email.
   - If not found → `401 Unauthorized` (InvalidCredentialsException).
3. BCrypt password verification is performed.
   - If mismatch → `401 Unauthorized`.
4. For admin login: role is verified to be `ADMIN`.
5. JWT tokens are generated and returned (access token in body, refresh token in cookie).

### 1.3 Two-Factor Authentication (2FA/OTP)

1. User submits email and password via `POST /api/auth/login-2fa` or `POST /api/auth/admin/login-2fa`.
2. Standard password verification is performed (same as 1.2).
3. A 6-digit OTP is generated using `OtpUtil`.
4. OTP is stored in `OtpCacheService` (in-memory `ConcurrentHashMap`) with 60-second expiry and max 3 verification attempts.
5. OTP is sent to the user's email via Gmail SMTP using a styled HTML template.
6. Response returns `200 OK` with message "OTP sent to email".
7. User submits OTP via `POST /api/auth/verify-otp`.
8. System verifies:
   - OTP exists and is not expired (60s window).
   - OTP matches the stored value.
   - Maximum attempts (3) have not been exceeded.
9. On success: JWT tokens are generated and returned. OTP is removed from cache.
10. On failure: attempt counter is incremented. After 3 failed attempts, OTP is invalidated.

### 1.4 Token Refresh

1. Client sends `POST /api/auth/refresh` with the refresh token in the `HttpOnly` cookie.
2. System validates the refresh token via `JwtUtil`.
3. New access token and new refresh token are generated (token rotation).
4. Old refresh token is invalidated; new one is set in the cookie.

### 1.5 Logout

1. Client sends `POST /api/auth/logout`.
2. The refresh token cookie is cleared by setting it with `maxAge=0`.
3. Response returns `200 OK`.

---

## 2. Expense Claim Workflows

### 2.1 Create a New Claim

1. Employee submits a multipart request via `POST /api/claims` with:
   - JSON: `title`, `description`, `expenseType`, `amount`, `expenseDate`
   - Binary: receipt file (optional)
2. **Validation pipeline**:
   - Bean Validation: required fields, title ≤ 255 chars, description present, amount > 0, date in past/present, valid `ExpenseCategory` enum.
   - Receipt validation: file ≤ 5 MB, type must be JPEG/PNG/GIF/WebP/PDF.
   - Monthly claim limit: total pending + approved claims for the current month must not exceed ₹20,000 (configurable via `app.policy.monthly-claim-limit`).
   - Duplicate check: no existing active claim with the same expense type, date, and amount.
3. Receipt is stored to disk with a UUID-based filename in the `receipts/` directory.
4. Claim is saved to the `expense_claims` table with status `PENDING`.
5. Response returns `201 Created` with full claim details.

### 2.2 View My Claims

1. Employee sends `GET /api/claims/my` with optional query parameters:
   - Filters: `status`, `expenseType`, `minAmount`, `maxAmount`, `startDate`, `endDate`, `search`
   - Pagination: `page`, `size` (max 100), `sortBy`, `sortOrder`
2. System constructs dynamic JPA Specifications based on the provided filters.
3. Only claims belonging to the authenticated user are returned.
4. Results are paginated with fetch joins (N+1 prevention).
5. Response returns `200 OK` with a `Page<ExpenseClaimResponseDTO>`.

### 2.3 Update a Pending Claim

1. Employee sends `PUT /api/claims/my/{claimId}` with updated data.
2. System verifies:
   - Claim exists.
   - Claim belongs to the authenticated user.
   - Claim status is `PENDING` (only pending claims can be updated).
3. Updated fields are applied; receipt is replaced if a new one is uploaded.
4. `updatedAt` timestamp is automatically set.
5. Response returns `200 OK` with updated claim details.

### 2.4 Delete a Pending Claim

1. Employee sends `DELETE /api/claims/my/{claimId}`.
2. System verifies ownership and `PENDING` status.
3. Associated receipt file is deleted from disk.
4. Claim record is deleted from the database.
5. Response returns `204 No Content`.

### 2.5 Request Reopen of a Rejected Claim

1. Employee sends `PUT /api/claims/my/{claimId}/request-reopen`.
2. System verifies:
   - Claim exists and belongs to the authenticated user.
   - Current status is `REJECTED` (only rejected claims can be reopened).
   - Claim is not `blocked` (blocked claims cannot be reopened).
3. Status is changed to `REQUEST_FOR_REOPENING`.
4. Original reviewer info (`reviewedBy`, `reviewedAt`) is preserved.
5. Response returns `200 OK` with updated claim.

### 2.6 Employee Dashboard Summary

1. Employee sends `GET /api/claims/my/dashboard`.
2. System calculates:
   - Per-status counts and total amounts (pending, approved, rejected, request for reopening).
   - Total count and amount across all statuses.
   - 7-month expense trend (monthly totals).
3. All calculations are scoped to the authenticated user only.
4. Response returns `200 OK` with `ExpenseDashboardSummaryDTO`.

### 2.7 Employee CSV Export

1. Employee sends `POST /api/claims/my/export` with their email.
2. System generates a CSV file containing all of the employee's claims.
3. CSV is sent as an email attachment to the provided address (async).
4. Response returns `200 OK` immediately.

---

## 3. Admin Review Workflows

### 3.1 View All Claims (Admin)

1. Admin sends `GET /api/admin/claims` with optional filters:
   - `status`, `expenseType`, `minAmount`, `maxAmount`, `startDate`, `endDate`, `search`
   - Pagination: `page`, `size`, `sortBy`, `sortOrder`
2. System constructs dynamic Specifications and returns all claims across all employees.
3. Response returns `200 OK` with paginated results.

### 3.2 Approve or Reject a Claim

1. Admin sends `PUT /api/admin/claims/{claimId}/review` with:
   - `status`: `APPROVED` or `REJECTED` (validated by `@ValidClaimReviewStatus`)
   - `adminComment`: optional comment (max 500 characters)
2. System verifies:
   - Claim exists.
   - Current status is `PENDING` or `REQUEST_FOR_REOPENING`.
   - Reviewer has ADMIN role.
3. Claim is updated:
   - Status → `APPROVED` or `REJECTED` (or `BLOCKED` if rejecting a `REQUEST_FOR_REOPENING`).
   - `reviewedBy` → current admin user.
   - `reviewedAt` → current timestamp.
   - `adminComment` → provided comment.
   - `blocked` → set to `true` if `REQUEST_FOR_REOPENING` is rejected.
4. **Async email notification** is sent to the employee with status details (HTML template).
5. Response returns `200 OK` with updated claim.

### 3.3 Bulk Approve/Reject

1. Admin sends `PUT /api/admin/claims/bulk-review` with a list of claim IDs and a review DTO.
2. Each claim is processed individually using the same logic as single review.
3. Notification emails are sent for each reviewed claim.
4. Response returns `200 OK` with a list of all updated claim DTOs.

### 3.4 Admin Dashboard

1. Admin sends `GET /api/admin/claims/dashboard`.
2. System returns aggregate statistics:
   - Total claims count, pending count, approved count, rejected count.
   - Total amounts per status.
3. Response returns `200 OK` with `DashboardStatsDTO`.

### 3.5 Weekly Statistics (Sparkline)

1. Admin sends `GET /api/admin/claims/weekly-stats?weekOffset=0`.
2. System returns daily claim counts for the specified week.
3. Used to render sparkline charts in the admin dashboard.

---

## 4. Conversation / Messaging Workflows

### 4.1 Send a Message

1. User sends `POST /api/users/claims/{claimId}/messages` with:
   - `recipientId`: UUID of the message recipient
   - `content`: message text
2. System validates:
   - Sender is not the same as recipient.
   - Exactly one participant has role `EMPLOYEE` and one has role `ADMIN`.
   - Claim exists.
3. System checks if a conversation already exists for this claim between the two participants.
   - If not → creates a new `Conversation` record.
4. Message is saved to the `messages` table.
5. Response returns `201 Created` with `MessageResponseDTO`.

### 4.2 Get Messages for a Claim

1. User sends `GET /api/users/claims/{claimId}/messages`.
2. System retrieves all messages for the claim's conversation, ordered chronologically.
3. Response returns `200 OK` with `List<MessageResponseDTO>`.

---

## 5. Reporting & Analytics Workflows

### 5.1 KPI Summary Report

1. Admin sends `GET /api/admin/reports/summary` with optional status and date range filters.
2. System computes:
   - Total, pending, approved, rejected claim counts and amounts.
   - Average approval time (in days).
   - Approval and rejection rates.
3. Response returns `200 OK` with `ReportSummaryDTO`.

### 5.2 Operational Analytics

1. Admin sends `GET /api/admin/reports/analytics` with optional filters.
2. System computes:
   - SLA aging buckets (claims pending > 3, 5, 7 days).
   - Approval time distribution.
   - Reopen insights (reopen rate, blocked rate).
   - Month-over-month comparison.
3. Response returns `200 OK` with `AnalyticsDTO`.

### 5.3 Monthly Trends

1. Admin sends `GET /api/admin/reports/trends?months=12`.
2. System aggregates claims by month for up to 24 months.
3. Returns submitted count, approved count, rejected count, and total amounts per month.
4. Response returns `200 OK` with `List<TrendDataPointDTO>`.

### 5.4 Category Breakdown

1. Admin sends `GET /api/admin/reports/category-breakdown` with optional date range.
2. System groups claims by expense category and calculates count + total amount per category.
3. Response returns `200 OK` with `List<CategoryBreakdownDTO>`.

### 5.5 Top Claimants

1. Admin sends `GET /api/admin/reports/top-claimants?limit=10` with optional date range.
2. System ranks employees by total approved claim amount.
3. Response returns `200 OK` with `List<TopClaimantDTO>`.

### 5.6 CSV Export (Download)

1. Admin sends `GET /api/admin/reports/export/csv` with optional status and date filters.
2. System streams claims as CSV using `StreamingResponseBody` (no in-memory buffering).
3. Response returns `200 OK` with `Content-Type: text/csv` and attachment disposition header.

### 5.7 CSV Export (Email)

1. Admin sends `POST /api/admin/reports/email-csv` with recipient email and optional filters.
2. System generates CSV in memory and sends it as an email attachment (async).
3. Response returns `200 OK` immediately.

---

## 6. Error Handling Workflow

All exceptions flow through the centralized `GlobalExceptionHandler` (`@ControllerAdvice`):

| Exception | HTTP Status | Use Case |
|-----------|-------------|----------|
| `BadRequestException` | 400 | Invalid input, status mismatch |
| `MethodArgumentNotValidException` | 400 | Bean Validation failures |
| `ConstraintViolationException` | 400 | Path/query param validation |
| `MaxUploadSizeExceededException` | 400 | Receipt file too large (> 5 MB) |
| `InvalidCredentialsException` | 401 | Wrong password or invalid JWT |
| `ForbiddenActionException` | 403 | Unauthorized action (e.g., employee accessing admin endpoint) |
| `ResourceNotFoundException` | 404 | Claim/user not found |
| `ConflictException` | 409 | Duplicate claim |
| `ResourceAlreadyExistsException` | 409 | Duplicate email registration |
| `Exception` (catch-all) | 500 | Unexpected server errors |

Each error response follows a consistent `ApiErrorResponse` structure:
```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Descriptive error message",
  "errorId": "unique-uuid-for-log-correlation",
  "timestamp": "2024-01-15T10:30:00Z"
}
```

The `errorId` field links the client-facing error to detailed server-side logs for debugging.
