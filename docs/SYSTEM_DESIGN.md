# System Design & Architecture Diagrams

This document contains all architectural and design diagrams for the **DicePay — Employee Expense Reimbursement System**, rendered using Mermaid syntax.

---

## Table of Contents

1. [ER Diagram (Entity-Relationship)](#1-er-diagram)
2. [Class Diagram](#2-class-diagram)
3. [Sequence Diagrams](#3-sequence-diagrams)
4. [Activity Diagrams](#4-activity-diagrams)
5. [Use Case Diagram](#5-use-case-diagram)
6. [Deployment Architecture](#6-deployment-architecture)

---

## 1. ER Diagram

The database consists of 4 tables with well-defined foreign-key relationships and comprehensive indexing.

```mermaid
erDiagram
    USERS {
        UUID id PK "Primary key"
        VARCHAR name "NOT NULL"
        VARCHAR email "NOT NULL, UNIQUE"
        TEXT password_hash "NOT NULL"
        VARCHAR role "NOT NULL (EMPLOYEE | ADMIN)"
        TIMESTAMP created_at "NOT NULL, auto-set"
    }

    EXPENSE_CLAIMS {
        UUID id PK "Primary key"
        UUID user_id FK "NOT NULL → users.id"
        VARCHAR title "NOT NULL"
        VARCHAR expense_type "NOT NULL (TRAVEL | MEALS | OFFICE_SUPPLIES | OTHER)"
        DECIMAL amount "NOT NULL, > 0, precision(19,2)"
        TEXT description "NOT NULL"
        DATE expense_date "NOT NULL"
        TEXT receipt_path "Nullable, file path on disk"
        VARCHAR status "NOT NULL (PENDING | APPROVED | REJECTED | REQUEST_FOR_REOPENING | BLOCKED)"
        TIMESTAMP created_at "NOT NULL, auto-set"
        TIMESTAMP updated_at "Nullable, auto-updated"
        TEXT admin_comment "Nullable"
        UUID reviewed_by FK "Nullable → users.id"
        TIMESTAMP reviewed_at "Nullable"
        BOOLEAN blocked "NOT NULL, default false"
    }

    CONVERSATIONS {
        UUID id PK "Primary key"
        UUID claim_id FK "Nullable → expense_claims.id"
        UUID employee_id FK "NOT NULL → users.id"
        UUID admin_id FK "Nullable → users.id"
        TIMESTAMP created_at "NOT NULL, auto-set"
    }

    MESSAGES {
        UUID id PK "Primary key"
        UUID conversation_id FK "NOT NULL → conversations.id"
        UUID sender_id FK "NOT NULL → users.id"
        TEXT message "NOT NULL"
        TIMESTAMP created_at "NOT NULL, auto-set"
    }

    USERS ||--o{ EXPENSE_CLAIMS : "submits (user_id)"
    USERS ||--o{ EXPENSE_CLAIMS : "reviews (reviewed_by)"
    USERS ||--o{ CONVERSATIONS : "participates as employee"
    USERS ||--o{ CONVERSATIONS : "participates as admin"
    USERS ||--o{ MESSAGES : "sends"
    EXPENSE_CLAIMS ||--o{ CONVERSATIONS : "discussed in"
    CONVERSATIONS ||--o{ MESSAGES : "contains"
```

### Database Indexes

| Table | Index Name | Column(s) | Purpose |
|-------|-----------|-----------|---------|
| `users` | `users_idx_users_role` | `role` | Filter by role (ADMIN/EMPLOYEE) |
| `expense_claims` | `idx_expense_claims_user_id` | `user_id` | Fast lookup of claims by employee |
| `expense_claims` | `idx_expense_claims_user_created` | `user_id, created_at` | Employee dashboard sorted by date |
| `expense_claims` | `idx_expense_claims_status` | `status` | Filter by claim status |
| `expense_claims` | `idx_expense_claims_status_created` | `status, created_at` | Admin dashboard filtering |
| `expense_claims` | `idx_expense_claims_expense_type` | `expense_type` | Category-based queries |
| `expense_claims` | `idx_expense_claims_amount` | `amount` | Amount range filtering |
| `expense_claims` | `idx_expense_claims_expense_date` | `expense_date` | Date range filtering |
| `expense_claims` | `idx_expense_claims_reviewed_by` | `reviewed_by` | Admin review history |
| `expense_claims` | `idx_expense_claims_created` | `created_at` | Time-series sorting |
| `conversations` | `idx_conversations_claim_id` | `claim_id` | Lookup conversations by claim |
| `conversations` | `idx_conversations_employee_id` | `employee_id` | Lookup by employee |
| `conversations` | `idx_conversations_admin_id` | `admin_id` | Lookup by admin |
| `messages` | `idx_messages_conversation_id` | `conversation_id` | Get messages in a conversation |
| `messages` | `idx_messages_sender_id` | `sender_id` | Get messages by sender |

---

## 2. Class Diagram

### 2.1 Layered Architecture Overview

```mermaid
classDiagram
    direction TB

    class Controller {
        <<layer>>
        AuthController
        EmployeeClaimController
        AdminClaimController
        AdminReportsController
        UserController
        ProtectedController
    }

    class Service {
        <<layer>>
        ExpenseClaimService
        AuthService
        ReportService
        UserService
        ConversationService
        OtpCacheService
        ClaimNotificationService
    }

    class Repository {
        <<layer>>
        ExpenseClaimRepository
        UserRepository
        ConversationRepository
        MessageRepository
    }

    class Security {
        <<layer>>
        JwtAuthFilter
        JwtUtil
        SecurityUtils
        WebSecurityConfig
    }

    Controller --> Service : delegates to
    Service --> Repository : persists via
    Security --> Controller : filters requests
    Service --> Security : extracts auth context
```

### 2.2 Detailed Service Layer

```mermaid
classDiagram
    direction TB

    class ExpenseClaimService {
        <<interface>>
        +createClaim(UUID, DTO, MultipartFile) ResponseDTO
        +getClaimById(UUID) ResponseDTO
        +getEmployeeClaims(UUID, Criteria, Pageable) Page
        +updateClaim(UUID, UUID, DTO, MultipartFile) ResponseDTO
        +deleteClaim(UUID, UUID) void
        +requestReopen(UUID, UUID) ResponseDTO
        +getAllClaims(Criteria, Pageable) Page
        +getClaimByIdForAdmin(UUID) ResponseDTO
        +reviewClaim(UUID, ReviewDTO) ResponseDTO
        +getEmployeeDashboardSummary(UUID) DashboardDTO
        +getAdminDashboardSummary() DashboardDTO
        +getWeeklyClaimStats(int) List~WeeklyStatsDTO~
        +bulkReviewClaims(List~UUID~, ReviewDTO) List~ResponseDTO~
    }

    class AuthService {
        +register(RegisterRequest) AuthResponse
        +login(LoginRequest) AuthResponse
        +adminLogin(LoginRequest) AuthResponse
        +refreshTokens(String) AuthResponse
        +login2FA(LoginRequest) OtpSentResponse
        +adminLogin2FA(LoginRequest) OtpSentResponse
        +verifyOtp(OtpVerifyRequest) AuthResponse
    }

    class ReportService {
        <<interface>>
        +getReportSummary(String, LocalDate, LocalDate) ReportSummaryDTO
        +getAnalytics(String, LocalDate, LocalDate) AnalyticsDTO
        +getCategoryBreakdown(LocalDate, LocalDate) List
        +getTopClaimants(int, LocalDate, LocalDate) List
        +getMonthlyTrends(int) List
        +streamClaimsAsCsv(String, LocalDate, LocalDate, OutputStream) void
        +generateAndEmailReport(ReportEmailRequestDTO) void
    }

    class UserService {
        <<interface>>
        +getUserByEmail(String) UserResponseDTO
    }

    class ConversationService {
        <<interface>>
        +sendMessage(UUID, SendMessageRequestDTO) MessageResponseDTO
        +getMessages(UUID) List~MessageResponseDTO~
    }

    class ClaimNotificationService {
        +notifyClaimReviewed(ExpenseClaim) void
    }

    class OtpCacheService {
        +storeOtp(String, String) void
        +verifyOtp(String, String) boolean
        +getOtp(String) String
        +removeOtp(String) void
    }

    class ExpenseClaimServiceImpl {
        -expenseClaimRepository
        -userRepository
        -conversationRepository
        -messageRepository
        -expenseClaimMapper
        -claimNotificationService
        -appProperties
    }

    ExpenseClaimServiceImpl ..|> ExpenseClaimService
    ReportServiceImpl ..|> ReportService
    UserServiceImpl ..|> UserService
    ConversationServiceImpl ..|> ConversationService
```

### 2.3 Entity Model

```mermaid
classDiagram
    direction LR

    class User {
        -UUID id
        -String name
        -String email
        -String passwordHash
        -Role role
        -OffsetDateTime createdAt
    }

    class ExpenseClaim {
        -UUID id
        -User user
        -String title
        -ExpenseCategory expenseType
        -BigDecimal amount
        -String description
        -LocalDate expenseDate
        -String receiptPath
        -ClaimStatus status
        -OffsetDateTime createdAt
        -OffsetDateTime updatedAt
        -String adminComment
        -User reviewedBy
        -OffsetDateTime reviewedAt
        -boolean blocked
    }

    class Conversation {
        -UUID id
        -ExpenseClaim claim
        -User employee
        -User admin
        -OffsetDateTime createdAt
    }

    class Message {
        -UUID id
        -Conversation conversation
        -User sender
        -String message
        -OffsetDateTime createdAt
    }

    class Role {
        <<enumeration>>
        EMPLOYEE
        ADMIN
    }

    class ClaimStatus {
        <<enumeration>>
        PENDING
        APPROVED
        REJECTED
        REQUEST_FOR_REOPENING
        BLOCKED
    }

    class ExpenseCategory {
        <<enumeration>>
        TRAVEL
        MEALS
        OFFICE_SUPPLIES
        OTHER
    }

    User "1" --> "*" ExpenseClaim : submits
    User "1" --> "*" ExpenseClaim : reviews
    User "1" --> "*" Conversation : employee
    User "1" --> "*" Conversation : admin
    User "1" --> "*" Message : sends
    ExpenseClaim "1" --> "*" Conversation : discussed in
    Conversation "1" --> "*" Message : contains
    ExpenseClaim --> ClaimStatus
    ExpenseClaim --> ExpenseCategory
    User --> Role
```

---

## 3. Sequence Diagrams

### 3.1 Employee Registration & Login (with 2FA)

```mermaid
sequenceDiagram
    actor Employee
    participant AuthCtrl as AuthController
    participant AuthSvc as AuthService
    participant OtpSvc as OtpCacheService
    participant EmailSvc as EmailService
    participant JwtUtil as JwtUtil
    participant UserRepo as UserRepository
    participant DB as PostgreSQL

    Note over Employee,DB: Registration Flow
    Employee->>AuthCtrl: POST /api/auth/register
    AuthCtrl->>AuthSvc: register(request)
    AuthSvc->>UserRepo: findByEmail(email)
    UserRepo->>DB: SELECT * FROM users WHERE email = ?
    DB-->>UserRepo: null (not found)
    AuthSvc->>AuthSvc: encode password (BCrypt)
    AuthSvc->>UserRepo: save(user)
    UserRepo->>DB: INSERT INTO users
    AuthSvc->>JwtUtil: generateAccessToken(email, role, userId)
    AuthSvc->>JwtUtil: generateRefreshToken(email)
    AuthSvc-->>AuthCtrl: AuthResponse(token, refreshToken)
    AuthCtrl-->>Employee: 201 Created + Set-Cookie: refreshToken (HttpOnly)

    Note over Employee,DB: Login with 2FA Flow
    Employee->>AuthCtrl: POST /api/auth/login-2fa
    AuthCtrl->>AuthSvc: login2FA(request)
    AuthSvc->>UserRepo: findByEmail(email)
    UserRepo->>DB: SELECT * FROM users WHERE email = ?
    AuthSvc->>AuthSvc: verify password (BCrypt)
    AuthSvc->>OtpSvc: storeOtp(email, otp)
    AuthSvc->>EmailSvc: sendOtpEmail(email, otp, name)
    EmailSvc-->>Employee: OTP Email (SMTP)
    AuthSvc-->>AuthCtrl: OtpSentResponse
    AuthCtrl-->>Employee: 200 OK "OTP sent"

    Employee->>AuthCtrl: POST /api/auth/verify-otp
    AuthCtrl->>AuthSvc: verifyOtp(request)
    AuthSvc->>OtpSvc: verifyOtp(email, otp)
    OtpSvc-->>AuthSvc: true
    AuthSvc->>JwtUtil: generateAccessToken(...)
    AuthSvc->>JwtUtil: generateRefreshToken(...)
    AuthSvc-->>AuthCtrl: AuthResponse
    AuthCtrl-->>Employee: 200 OK + JWT tokens
```

### 3.2 Expense Claim Submission & Review

```mermaid
sequenceDiagram
    actor Employee
    actor Admin
    participant EmpCtrl as EmployeeClaimController
    participant AdminCtrl as AdminClaimController
    participant ClaimSvc as ExpenseClaimService
    participant NotifSvc as ClaimNotificationService
    participant EmailSvc as EmailService
    participant ClaimRepo as ExpenseClaimRepository
    participant DB as PostgreSQL

    Note over Employee,DB: Claim Creation
    Employee->>EmpCtrl: POST /api/claims (multipart: JSON + receipt)
    EmpCtrl->>ClaimSvc: createClaim(userId, dto, receipt)
    ClaimSvc->>ClaimSvc: validate (amount, date, category)
    ClaimSvc->>ClaimSvc: check monthly limit (₹20,000)
    ClaimSvc->>ClaimSvc: check duplicate claim
    ClaimSvc->>ClaimSvc: store receipt to disk (UUID filename)
    ClaimSvc->>ClaimRepo: save(claim) [status=PENDING]
    ClaimRepo->>DB: INSERT INTO expense_claims
    ClaimSvc-->>EmpCtrl: ExpenseClaimResponseDTO
    EmpCtrl-->>Employee: 201 Created

    Note over Admin,DB: Admin Reviews Claim
    Admin->>AdminCtrl: GET /api/admin/claims?status=PENDING
    AdminCtrl->>ClaimSvc: getAllClaims(criteria, pageable)
    ClaimSvc->>ClaimRepo: findAll(specs, pageable) [FETCH JOIN]
    ClaimRepo->>DB: SELECT with JOIN FETCH
    ClaimSvc-->>AdminCtrl: Page<ResponseDTO>
    AdminCtrl-->>Admin: 200 OK (paginated list)

    Admin->>AdminCtrl: PUT /api/admin/claims/{id}/review
    AdminCtrl->>ClaimSvc: reviewClaim(id, reviewDTO)
    ClaimSvc->>ClaimRepo: findById(id)
    ClaimSvc->>ClaimSvc: verify status is PENDING or REQUEST_FOR_REOPENING
    ClaimSvc->>ClaimSvc: set status, adminComment, reviewedBy, reviewedAt
    ClaimSvc->>ClaimRepo: save(claim)
    ClaimRepo->>DB: UPDATE expense_claims SET status=APPROVED
    ClaimSvc->>NotifSvc: notifyClaimReviewed(claim) [ASYNC]
    NotifSvc->>EmailSvc: sendHtmlEmail(to, subject, body)
    EmailSvc-->>Employee: Status change email (SMTP)
    ClaimSvc-->>AdminCtrl: ResponseDTO
    AdminCtrl-->>Admin: 200 OK
```

### 3.3 JWT Authentication Filter Chain

```mermaid
sequenceDiagram
    actor Client
    participant Filter as JwtAuthFilter
    participant JwtUtil as JwtUtil
    participant SecCtx as SecurityContext
    participant Controller as Controller
    participant Service as Service

    Client->>Filter: HTTP Request + Authorization: Bearer <token>
    Filter->>Filter: extract token from header
    alt Token present
        Filter->>JwtUtil: validateToken(token)
        alt Token valid
            JwtUtil->>JwtUtil: parse claims (email, role, userId)
            JwtUtil-->>Filter: Claims
            Filter->>SecCtx: set Authentication
            Filter->>Controller: proceed with request
            Controller->>Service: business logic
            Service-->>Controller: result
            Controller-->>Client: 200 OK
        else Token expired/invalid
            JwtUtil-->>Filter: InvalidCredentialsException
            Filter-->>Client: 401 Unauthorized
        end
    else No token (public endpoint)
        Filter->>Controller: proceed without auth
        Controller-->>Client: response
    end
```

### 3.4 Conversation (Messaging) Flow

```mermaid
sequenceDiagram
    actor Employee
    actor Admin
    participant UserCtrl as UserController
    participant ConvSvc as ConversationService
    participant ConvRepo as ConversationRepository
    participant MsgRepo as MessageRepository
    participant DB as PostgreSQL

    Employee->>UserCtrl: POST /api/users/claims/{claimId}/messages
    Note right of Employee: {recipientId: adminUUID, content: "Question about claim"}
    UserCtrl->>ConvSvc: sendMessage(claimId, requestDTO)
    ConvSvc->>ConvSvc: identify sender (from JWT)
    ConvSvc->>ConvSvc: validate sender ≠ recipient
    ConvSvc->>ConvSvc: validate 1 EMPLOYEE + 1 ADMIN
    ConvSvc->>ConvRepo: findByClaimAndEmployeeAndAdmin(...)
    alt Conversation exists
        ConvRepo-->>ConvSvc: existing Conversation
    else New conversation
        ConvSvc->>ConvRepo: save(new Conversation)
        ConvRepo->>DB: INSERT INTO conversations
    end
    ConvSvc->>MsgRepo: save(message)
    MsgRepo->>DB: INSERT INTO messages
    ConvSvc-->>UserCtrl: MessageResponseDTO
    UserCtrl-->>Employee: 201 Created

    Admin->>UserCtrl: GET /api/users/claims/{claimId}/messages
    UserCtrl->>ConvSvc: getMessages(claimId)
    ConvSvc->>MsgRepo: findByConversation(...)
    MsgRepo->>DB: SELECT * ORDER BY created_at
    ConvSvc-->>UserCtrl: List<MessageResponseDTO>
    UserCtrl-->>Admin: 200 OK
```

---

## 4. Activity Diagrams

### 4.1 Expense Claim Lifecycle

```mermaid
stateDiagram-v2
    [*] --> PENDING : Employee submits claim
    
    PENDING --> APPROVED : Admin approves
    PENDING --> REJECTED : Admin rejects

    REJECTED --> REQUEST_FOR_REOPENING : Employee requests reopen
    
    REQUEST_FOR_REOPENING --> APPROVED : Admin approves reopened claim
    REQUEST_FOR_REOPENING --> BLOCKED : Admin rejects reopened claim
    
    APPROVED --> [*] : Final state
    BLOCKED --> [*] : Final state (no further action)

    note right of PENDING
        Employee can edit or delete
        while in PENDING status
    end note

    note right of REJECTED
        Employee can request
        reopen (one chance)
    end note

    note right of BLOCKED
        No further actions
        allowed on this claim
    end note
```

### 4.2 Claim Creation Validation Flow

```mermaid
flowchart TD
    A[Employee submits claim] --> B{All required fields present?}
    B -- No --> B1[400 Bad Request: validation errors]
    B -- Yes --> C{Amount > 0?}
    C -- No --> C1[400 Bad Request: invalid amount]
    C -- Yes --> D{Expense date in past/present?}
    D -- No --> D1[400 Bad Request: future date]
    D -- Yes --> E{Valid expense category?}
    E -- No --> E1[400 Bad Request: invalid category]
    E -- Yes --> F{Receipt file valid?}
    F -- No --> F1[400 Bad Request: invalid file type/size]
    F -- Yes --> G{Monthly limit check}
    G -- Over limit --> G1[400 Bad Request: monthly limit exceeded ₹20,000]
    G -- Under limit --> H{Duplicate claim check}
    H -- Duplicate found --> H1[409 Conflict: duplicate claim]
    H -- No duplicate --> I[Store receipt to disk]
    I --> J[Save claim with status PENDING]
    J --> K[201 Created: return claim details]

    style B1 fill:#f44,color:white
    style C1 fill:#f44,color:white
    style D1 fill:#f44,color:white
    style E1 fill:#f44,color:white
    style F1 fill:#f44,color:white
    style G1 fill:#f44,color:white
    style H1 fill:#f44,color:white
    style K fill:#4a4,color:white
```

### 4.3 Admin Report Generation Flow

```mermaid
flowchart TD
    A[Admin requests report] --> B{Report type?}
    
    B --> C[KPI Summary]
    C --> C1[Query: total/pending/approved/rejected counts & amounts]
    C1 --> C2[Calculate avg approval time, rates]
    C2 --> Z[Return ReportSummaryDTO]
    
    B --> D[Analytics]
    D --> D1[SLA aging: 3/5/7-day buckets]
    D1 --> D2[Approval time distribution]
    D2 --> D3[Reopen insights]
    D3 --> D4[Month-over-month comparison]
    D4 --> Z2[Return AnalyticsDTO]
    
    B --> E[CSV Export]
    E --> E1[Stream claims matching filters]
    E1 --> E2[Write CSV headers + rows]
    E2 --> F{Delivery method?}
    F --> F1[HTTP Download: StreamingResponseBody]
    F --> F2[Email: send as attachment]
    
    B --> G[Trends]
    G --> G1[Aggregate by month up to 24 months]
    G1 --> Z3[Return List of TrendDataPointDTO]
    
    B --> H[Category Breakdown]
    H --> H1[Group by expense type with optional date filter]
    H1 --> Z4[Return List of CategoryBreakdownDTO]
    
    B --> I[Top Claimants]
    I --> I1[Rank employees by total approved amount]
    I1 --> Z5[Return List of TopClaimantDTO]
```

---

## 5. Use Case Diagram

```mermaid
flowchart LR
    subgraph Actors
        E((Employee))
        A((Admin))
    end

    subgraph Authentication
        UC1[Register Account]
        UC2[Login with JWT]
        UC3[Login with 2FA/OTP]
        UC4[Refresh Token]
        UC5[Logout]
    end

    subgraph Employee Operations
        UC6[Create Expense Claim]
        UC7[Upload Receipt]
        UC8[View My Claims]
        UC9[Update Pending Claim]
        UC10[Delete Pending Claim]
        UC11[Request Reopen]
        UC12[View Dashboard Summary]
        UC13[Export My Claims CSV]
    end

    subgraph Messaging
        UC14[Send Message on Claim]
        UC15[View Claim Messages]
    end

    subgraph Admin Operations
        UC16[View All Claims]
        UC17[Approve Claim]
        UC18[Reject Claim]
        UC19[Bulk Approve/Reject]
        UC20[View Admin Dashboard]
        UC21[View Weekly Stats]
    end

    subgraph Reports & Analytics
        UC22[View KPI Summary]
        UC23[View Analytics]
        UC24[View Monthly Trends]
        UC25[View Category Breakdown]
        UC26[View Top Claimants]
        UC27[Export CSV Report]
        UC28[Email CSV Report]
    end

    subgraph User Profile
        UC29[View My Profile]
    end

    E --- UC1
    E --- UC2
    E --- UC3
    E --- UC4
    E --- UC5
    E --- UC6
    E --- UC7
    E --- UC8
    E --- UC9
    E --- UC10
    E --- UC11
    E --- UC12
    E --- UC13
    E --- UC14
    E --- UC15
    E --- UC29

    A --- UC2
    A --- UC3
    A --- UC4
    A --- UC5
    A --- UC16
    A --- UC17
    A --- UC18
    A --- UC19
    A --- UC20
    A --- UC21
    A --- UC22
    A --- UC23
    A --- UC24
    A --- UC25
    A --- UC26
    A --- UC27
    A --- UC28
    A --- UC14
    A --- UC15
    A --- UC29
```

---

## 6. Deployment Architecture

```mermaid
flowchart TB
    subgraph Docker Compose
        subgraph Frontend["Frontend Container (dicepay-frontend)"]
            NGINX[NGINX :80]
            VUE[Vue 3 SPA]
        end

        subgraph Backend["Backend Container (dicepay-backend)"]
            SPRING[Spring Boot :8080]
            JWT[JWT Auth Filter]
            SVC[Service Layer]
            JPA[JPA / Hibernate]
        end

        subgraph Database["Database Container (dicepay-db)"]
            PG[(PostgreSQL 16)]
        end

        subgraph Volumes
            PGDATA[pgdata volume]
            RECEIPTS[receipts volume]
        end
    end

    subgraph External
        SMTP[Gmail SMTP Server]
        BROWSER[User Browser]
    end

    BROWSER -->|":5173"| NGINX
    NGINX -->|"proxy /api/*"| SPRING
    SPRING --> JWT --> SVC --> JPA
    JPA -->|":5432"| PG
    PG --- PGDATA
    SPRING --- RECEIPTS
    SVC -->|"Async"| SMTP

    style Frontend fill:#42b883,color:white
    style Backend fill:#6db33f,color:white
    style Database fill:#336791,color:white
```

### Container Configuration

| Service | Image | Memory Limit | Health Check | Port |
|---------|-------|-------------|-------------|------|
| `postgres` | `postgres:16-alpine` | 512 MB | `pg_isready` every 5s | 5432 |
| `backend` | Custom (Maven + JRE 17) | 768 MB | `/api/actuator/health` every 15s | 8080 |
| `frontend` | Custom (Node + NGINX) | 128 MB | `wget --spider` every 15s | 5173→80 |
