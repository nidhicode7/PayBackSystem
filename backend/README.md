# Employee Expense Reimbursement System — Backend

Spring Boot REST API for managing employee expense reimbursement workflows with JWT authentication, role-based access control, and comprehensive reporting.

## Tech Stack

- **Java 17** — Language runtime
- **Spring Boot 3.3.5** — Application framework
- **Spring Security 6.x** — JWT-based authentication & authorization
- **Spring Data JPA** — Database persistence (Hibernate ORM)
- **Spring Validation** — Bean Validation 3.0 with custom validators
- **PostgreSQL 16** — Relational database
- **Lombok** — Boilerplate code reduction
- **JJWT 0.12.3** — JWT token generation, parsing, and validation
- **JaCoCo 0.8.11** — Code coverage reporting
- **Logback** — Structured + async file logging
- **Maven** — Build and dependency management

## Project Structure

```
src/main/java/in/dicepay/reimbursement/
├── EmployeeExpenseReimbursementSystemApplication.java  # Main entry point (@EnableAsync)
├── client/                 # External API clients
├── common/                 # Global exception handler, DB initializer, error responses
│   ├── GlobalExceptionHandler.java   # @ControllerAdvice — handles 14 exception types
│   ├── DatabaseInitializer.java      # Idempotent schema setup (tables, indexes, enums)
│   ├── BusinessException.java        # Abstract base exception class
│   └── ApiErrorResponse.java         # Standard error response with unique errorId
├── config/                 # Configuration classes
│   ├── WebSecurityConfig.java   # Security filter chain (JWT + role-based access)
│   ├── CorsConfig.java          # CORS configuration
│   ├── AppProperties.java       # Configurable policy limits
│   ├── JwtProperties.java       # JWT secret, expiry settings
│   └── AdminProperties.java     # Admin credentials
├── controller/             # REST API controllers
│   ├── AuthController.java             # Registration, login, 2FA, refresh, logout
│   ├── EmployeeClaimController.java    # Employee CRUD, dashboard, CSV export
│   ├── AdminClaimController.java       # Admin review, bulk ops, dashboard
│   ├── AdminReportsController.java     # Reports, analytics, CSV export
│   ├── UserController.java             # Profile, receipts, messaging
│   └── ProtectedController.java        # Auth-check endpoint
├── dto/                    # Data Transfer Objects (request/response)
│   ├── ExpenseClaimRequestDTO.java     # Claim creation/update
│   ├── ExpenseClaimResponseDTO.java    # Claim response
│   ├── ExpenseClaimReviewDTO.java      # Admin review input
│   ├── LoginRequest.java / LoginResponse.java
│   ├── RegisterRequest.java / RegisterResponse.java
│   ├── AuthResponse.java              # Internal auth DTO
│   ├── OtpSentResponse.java / OtpVerifyRequest.java
│   ├── SendMessageRequestDTO.java / MessageResponseDTO.java
│   └── report/                         # Report-specific DTOs
│       ├── ReportSummaryDTO.java
│       ├── AnalyticsDTO.java
│       ├── CategoryBreakdownDTO.java
│       ├── TopClaimantDTO.java
│       ├── TrendDataPointDTO.java
│       └── ReportEmailRequestDTO.java
├── enums/                  # Type-safe enumerations
│   ├── ClaimStatus.java    # PENDING, APPROVED, REJECTED, REQUEST_FOR_REOPENING, BLOCKED
│   ├── ExpenseCategory.java # TRAVEL, MEALS, OFFICE_SUPPLIES, OTHER
│   └── Role.java           # EMPLOYEE, ADMIN
├── mapper/                 # Entity ↔ DTO converters
│   ├── ExpenseClaimMapper.java   # 5 mapping methods
│   ├── UserMapper.java           # User entity ↔ DTO
│   └── ConversationMapper.java   # Message entity → DTO
├── model/                  # JPA Entities
│   ├── User.java                 # Users table (UUID PK)
│   ├── ExpenseClaim.java         # Claims table (9 indexes, lazy-loaded fields)
│   ├── Conversation.java         # Conversations table (employee + admin)
│   ├── Message.java              # Messages table
│   └── ExpenseClaimSummary.java  # Projection POJO (dashboard queries)
├── repository/             # Spring Data JPA repositories
│   ├── ExpenseClaimRepository.java         # JpaRepository + JpaSpecificationExecutor
│   ├── ExpenseClaimRepositoryCustom.java   # Custom interface for summary queries
│   ├── ExpenseClaimRepositoryImpl.java     # Custom implementation with JPQL
│   ├── ExpenseClaimSpecifications.java     # Dynamic query composition
│   ├── UserRepository.java
│   ├── ConversationRepository.java
│   └── MessageRepository.java
├── security/               # JWT & authentication
│   ├── JwtAuthFilter.java    # OncePerRequestFilter — JWT extraction & validation
│   ├── JwtUtil.java          # Token generation, parsing, claim extraction
│   └── SecurityUtils.java    # Thread-safe auth context helpers
├── service/                # Business logic layer
│   ├── ExpenseClaimService.java        # Interface (13 methods)
│   ├── ExpenseClaimServiceImpl.java    # Implementation with @Transactional
│   ├── AuthService.java               # Registration, login, 2FA, token refresh
│   ├── UserService.java / UserServiceImpl.java
│   ├── ReportService.java / ReportServiceImpl.java
│   ├── ConversationService.java / ConversationServiceImpl.java
│   ├── OtpCacheService.java           # In-memory OTP cache (ConcurrentHashMap)
│   ├── ClaimNotificationService.java  # @Async email notifications
│   └── EmailService.java / OtpUtil.java / MediaTypeUtils.java
└── validation/             # Custom Bean Validation
    ├── ValidExpenseClaim.java              # Annotation
    ├── ExpenseClaimValidator.java          # DTO-level validation
    ├── ExpenseClaimEntityValidator.java    # Entity-level validation
    ├── ValidClaimReviewStatus.java         # Annotation
    └── ClaimReviewStatusValidator.java     # Review status validation
```

## Running Locally

### Prerequisites
- Java 17+ (the Maven wrapper `./mvnw` is included)
- PostgreSQL 16+ (or use Docker: `docker run -d -p 5432:5432 -e POSTGRES_PASSWORD=postgres postgres:16-alpine`)

### Secrets

Secrets are never committed. Copy the example and fill it in; `.env` is git-ignored and
loaded automatically via `spring.config.import`:

```bash
cp .env.example .env
```

### Build & Run

```bash
# Build (skip tests for faster startup)
./mvnw clean install -DskipTests

# Run
./mvnw spring-boot:run
```

The API starts at **http://localhost:8080/api**.

### Run Tests

```bash
# All tests
./mvnw test

# With coverage report
./mvnw verify

# View JaCoCo report
open target/site/jacoco/index.html
```

**Test coverage:** ~96% instruction / ~95% branch across 458+ tests.

## Configuration

Key settings in `src/main/resources/application.properties`:

| Property | Default | Description |
|----------|---------|-------------|
| `server.port` | `PORT` env, else 8080 | Server port |
| `server.servlet.context-path` | `/api` | API base path |
| `app.policy.monthly-claim-limit` | 20000 | Max monthly claim amount (INR) |
| `app.otp.enabled` | true | Enable/disable 2FA |
| `app.jwt.access-token-expiration-ms` | 1800000 | Access token validity (30 min) |
| `app.jwt.refresh-token-expiration-ms` | 604800000 | Refresh token validity (7 days) |
| `spring.datasource.hikari.maximum-pool-size` | 10 | DB connection pool size |

Environment variables (see `.env.example`):

| Variable | Required | Description |
|----------|----------|-------------|
| `APP_JWT_SECRET` | yes | Base64 256-bit JWT signing key (`openssl rand -base64 32`) |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | yes | Admin account seeded on startup |
| `SPRING_DATASOURCE_URL`, `_USERNAME`, `_PASSWORD` | no | PostgreSQL connection (defaults to local `postgres`) |
| `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` | for email | Gmail address + App Password (OTP, notifications) |
| `APP_COOKIE_SECURE` | prod | `true` to mark the refresh cookie `Secure` (HTTPS) |
| `CORS_ALLOWED_ORIGINS` | no | Comma-separated allowed origins (default `http://localhost:5173`) |

## Logging

Configured via `logback-spring.xml`:
- **Console** — Standard output (development)
- **File** — Rolling file appender (`logs/application.log`, max 50 MB per file, 30 days retention)
- **Async** — File logging uses `AsyncAppender` (queue size 1024, never blocks request threads)
