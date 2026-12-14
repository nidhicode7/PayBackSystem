# DicePay — Employee Expense Reimbursement System

A full-stack web application for managing employee expense reimbursement workflows, built with **Spring Boot** and **Vue 3**. Employees can submit expense claims with receipts, track status, and communicate with admins. Admins can review, approve/reject claims, generate reports, and export data.

---

## Table of Contents

- [Features](#features)
- [Tech Stack](#tech-stack)
- [Architecture Overview](#architecture-overview)
- [Project Structure](#project-structure)
- [Getting Started](#getting-started)
  - [Prerequisites](#prerequisites)
  - [Option 1: Docker Compose (Recommended)](#option-1-docker-compose-recommended)
  - [Option 2: Manual Setup](#option-2-manual-setup)
- [Deployment](#deployment)
- [API Endpoints](#api-endpoints)
- [Business Rules & Validations](#business-rules--validations)
- [Extension Features](#extension-features)
- [Testing](#testing)
- [Documentation](#documentation)

---

## Features

### Core (MVP)
- **Employee Registration & Login** — JWT-based authentication with HttpOnly refresh token cookies
- **Expense Claim Management** — Create, view, update, delete claims with receipt uploads (JPEG/PNG/GIF/WebP/PDF)
- **Admin Review Workflow** — Approve/reject claims with comments; blocked status for re-rejected reopens
- **Reopen Request** — Employees can request reopening of rejected claims (one chance)
- **Role-Based Access Control** — Separate EMPLOYEE and ADMIN permissions enforced at both API and service layers
- **Paginated & Filterable Lists** — Dynamic JPA Specifications for advanced search (status, type, amount range, date range, keyword)

### Extension Features (Beyond MVP)
- **Two-Factor Authentication (2FA/OTP)** — Email-based OTP with 60s expiry and 3-attempt lockout
- **Real-time Conversations** — Claim-scoped messaging between employees and admins
- **Analytics Dashboard** — KPI summaries, SLA aging, approval-time distribution, month-over-month comparison
- **CSV Export** — Streaming download or email delivery with filters
- **Monthly Trends & Category Breakdown** — Up to 24-month trend analysis and per-category reporting
- **Top Claimants Ranking** — Employees ranked by total approved amount
- **Bulk Approve/Reject** — Admin batch operations for efficiency
- **Email Notifications** — Async HTML emails on claim status changes via Gmail SMTP
- **Reimbursement Policy Page** — Frontend policy viewer with claim rules enforcement
- **Docker Deployment** — Production-grade `docker-compose.yml` with health checks, resource limits, graceful shutdown

---

## Tech Stack

### Backend
| Technology | Version | Purpose |
|-----------|---------|---------|
| Java | 17 | Language runtime |
| Spring Boot | 3.3.5 | Application framework |
| Spring Security | 6.x | Authentication & authorization (JWT) |
| Spring Data JPA | 3.x | Database persistence (Hibernate) |
| Spring Validation | 3.x | Input validation (Bean Validation 3.0) |
| PostgreSQL | 16 | Relational database |
| Lombok | 1.18.x | Boilerplate reduction |
| JJWT | 0.12.3 | JWT token generation & validation |
| JaCoCo | 0.8.11 | Code coverage reporting |
| Logback | 1.4.x | Structured + async file logging |
| Maven | 3.9+ | Build tool |

### Frontend
| Technology | Purpose |
|-----------|---------|
| Vue 3 | Reactive UI framework (Composition API) |
| TypeScript | Type-safe JavaScript |
| Vite | Build tool & dev server |
| Vue Router | Client-side routing |
| Vuex | State management |
| Tailwind CSS | Utility-first CSS framework |
| shadcn-vue | UI component library |
| Jest | Unit testing framework |
| NGINX | Production static file server |

### Infrastructure
| Technology | Purpose |
|-----------|---------|
| Docker | Containerization |
| Docker Compose | Multi-container orchestration |
| Gmail SMTP | Email delivery (OTP, notifications, reports) |

---

## Architecture Overview

```
┌──────────────────────────────────────────────────────────┐
│                  Docker Compose Network                    │
│                                                           │
│  ┌─────────────┐   ┌─────────────────┐   ┌────────────┐ │
│  │  Frontend    │   │    Backend      │   │ PostgreSQL │ │
│  │  (NGINX)     │──▶│  (Spring Boot)  │──▶│   (DB)     │ │
│  │  :5173       │   │  :8080          │   │  :5432     │ │
│  └─────────────┘   └────────┬────────┘   └────────────┘ │
│                              │                            │
│                              ▼                            │
│                     Gmail SMTP (Async)                    │
└──────────────────────────────────────────────────────────┘
```

The application follows a **layered architecture** pattern:

```
Controller → Service Interface → Service Implementation → Repository → Database
     ↑              ↑                     ↑
  Validation    Security           Mapper (Entity ↔ DTO)
```

**Design Principles:**
- **SOLID** — Interface-first services, constructor injection, single responsibility
- **Clean Architecture** — Controllers handle HTTP only; business logic in services
- **Specification Pattern** — Dynamic query composition for filtering
- **DTO Pattern** — Strict separation between API contracts and entity models
- **Async Processing** — Email notifications use `@Async` to avoid blocking HTTP responses

For detailed diagrams (ER, Class, Sequence, Activity, Use Case), see [docs/SYSTEM_DESIGN.md](docs/SYSTEM_DESIGN.md).

---

## Project Structure

```
PayBackSystem/
├── README.md                   # This file
├── docker-compose.yml          # Production deployment
├── docs/                       # Documentation
│   ├── SYSTEM_DESIGN.md        # ER, Class, Sequence, Activity, Use Case diagrams
│   └── WORKFLOWS.md            # Detailed workflow descriptions
├── backend/                    # Spring Boot API
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
│       ├── main/java/in/dicepay/reimbursement/
│       │   ├── controller/     # REST endpoints (6 controllers)
│       │   ├── service/        # Business logic (5 services + interfaces)
│       │   ├── model/          # JPA entities (User, ExpenseClaim, Conversation, Message)
│       │   ├── dto/            # Request/Response DTOs (20+ DTOs)
│       │   ├── security/       # JWT filter, util, security context
│       │   ├── common/         # Global exception handler, DB initializer
│       │   ├── mapper/         # Entity ↔ DTO mappers
│       │   ├── validation/     # Custom validators (claim, review status)
│       │   ├── config/         # Security, CORS, app properties
│       │   └── enums/          # Role, ClaimStatus, ExpenseCategory
│       ├── main/resources/
│       │   ├── application.properties
│       │   └── logback-spring.xml  # Async file logging
│       └── test/java/          # 458+ unit tests (~96% coverage)
└── frontend/                   # Vue 3 SPA
    ├── Dockerfile
    ├── package.json
    ├── nginx.conf
    └── src/
        ├── views/              # Page-level components (10 views)
        ├── components/         # Reusable UI components
        ├── services/           # API service layer
        ├── store/              # Vuex state management
        ├── router/             # Vue Router configuration
        ├── lib/                # Utilities (API client, auth, formatters)
        ├── hooks/              # Composables (toast, scroll, profile)
        └── tests/              # Jest unit tests (40+ test files)
```

---

## Getting Started

### Prerequisites

- **Docker** & **Docker Compose** (recommended) — OR:
- **Java 17+** (the Maven wrapper is included)
- **Node.js 20.19+ / 22.12+** and **npm**
- **PostgreSQL 16+**

### Configuration

The backend reads its secrets from environment variables. For local development, copy the
example file and fill it in — `backend/.env` is git-ignored and loaded automatically:

```bash
cp backend/.env.example backend/.env
# then edit backend/.env:
#   APP_JWT_SECRET   -> output of: openssl rand -base64 32
#   ADMIN_EMAIL / ADMIN_PASSWORD -> the admin account created on first start
#   SPRING_MAIL_USERNAME / SPRING_MAIL_PASSWORD -> Gmail address + Google App Password
```

The admin account is seeded on startup from `ADMIN_EMAIL` / `ADMIN_PASSWORD`; admin login is
completed with an OTP emailed to that address.

### Option 1: Docker Compose (Recommended)

```bash
git clone https://github.com/nidhicode7/PayBackSystem.git
cd PayBackSystem
cp backend/.env.example backend/.env   # and fill it in (see above)

# Start all services (PostgreSQL + Backend + Frontend)
docker compose up --build -d
docker compose ps
```

| Service | URL | Health Check |
|---------|-----|-------------|
| Frontend | http://localhost:5173 | `wget --spider` |
| Backend API | http://localhost:8080/api | `/api/actuator/health` |
| PostgreSQL | localhost:5432 | `pg_isready` |

Stop with `docker compose down` (add `-v` to also delete the database volume).

### Option 2: Manual Setup

#### 1. Start PostgreSQL

Use a local PostgreSQL installation, or run one in Docker:

```bash
docker run -d --name dicepay-db \
  -e POSTGRES_PASSWORD=postgres \
  -p 5432:5432 \
  postgres:16-alpine
```

The backend defaults to `localhost:5432`, database `postgres`, user/password `postgres`;
override with `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`.

#### 2. Start the Backend

```bash
cd backend
./mvnw spring-boot:run
```

The backend starts at http://localhost:8080/api.

#### 3. Start the Frontend

```bash
cd frontend
npm install
npm run dev
```

The frontend starts at http://localhost:5173 and proxies `/api` to the backend.

---

## Deployment

The frontend is deployed on **Vercel** and the backend on **Render**, with PostgreSQL on
**Neon** (any managed PostgreSQL works).

```
Browser ──▶ Vercel (Vue SPA) ──/api/*──▶ Render (Spring Boot) ──▶ Neon (PostgreSQL)
```

The SPA always calls `/api` on its own origin; `frontend/vercel.json` rewrites those requests
to the backend, so the refresh-token cookie stays first-party and no CORS is needed.

1. **Database** — create a Neon project and note the host, database, user and password.
2. **Backend (Render)** — *New → Blueprint*, pick this repository; `render.yaml` defines the
   `paybacksystem-api` Docker service. Enter the prompted environment variables:

   | Variable | Value |
   |----------|-------|
   | `SPRING_DATASOURCE_URL` | `jdbc:postgresql://<neon-host>/<db>?sslmode=require&stringtype=unspecified` |
   | `SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD` | Neon credentials |
   | `ADMIN_EMAIL` / `ADMIN_PASSWORD` | Admin account to seed |
   | `SPRING_MAIL_USERNAME` / `SPRING_MAIL_PASSWORD` | Gmail address + App Password |
   | `CORS_ALLOWED_ORIGINS` | Your Vercel URL, e.g. `https://paybacksystem.vercel.app` |

   `APP_JWT_SECRET` is generated by Render and `APP_COOKIE_SECURE` is set to `true`.
3. **Frontend (Vercel)** — import the repository with **Root Directory** `frontend`. If the
   Render service URL differs from `https://paybacksystem-api.onrender.com`, update the
   `/api` rewrite in `frontend/vercel.json`.

> Render's free tier sleeps after ~15 minutes of inactivity (the first request then takes
> about a minute), and uploaded receipts are stored on the container's disk, so they do not
> survive a redeploy.

---

## API Endpoints

### Authentication (`/api/auth`)

| Method | Endpoint | Description | Auth |
|--------|----------|-------------|------|
| POST | `/auth/register` | Register new employee | Public |
| POST | `/auth/login` | Employee login | Public |
| POST | `/auth/admin/login` | Admin login | Public |
| POST | `/auth/login-2fa` | Employee login with OTP | Public |
| POST | `/auth/admin/login-2fa` | Admin login with OTP | Public |
| POST | `/auth/verify-otp` | Verify OTP code | Public |
| POST | `/auth/refresh` | Refresh JWT tokens | Cookie |
| POST | `/auth/logout` | Logout (clear cookie) | Public |

### Employee Claims (`/api/claims`)

| Method | Endpoint | Description | Auth |
|--------|----------|-------------|------|
| POST | `/claims` | Create claim (multipart) | Employee |
| GET | `/claims/my` | List my claims (paginated, filterable) | Employee |
| GET | `/claims/my/{id}` | Get claim details | Employee |
| PUT | `/claims/my/{id}` | Update pending claim | Employee |
| DELETE | `/claims/my/{id}` | Delete pending claim | Employee |
| PUT | `/claims/my/{id}/request-reopen` | Request reopen of rejected claim | Employee |
| GET | `/claims/my/dashboard` | Employee dashboard summary | Employee |
| POST | `/claims/my/export` | Export my claims as CSV (email) | Employee |

### Admin Claims (`/api/admin/claims`)

| Method | Endpoint | Description | Auth |
|--------|----------|-------------|------|
| GET | `/admin/claims` | List all claims (filterable) | Admin |
| GET | `/admin/claims/{id}` | Get any claim details | Admin |
| PUT | `/admin/claims/{id}/review` | Approve/reject claim | Admin |
| PUT | `/admin/claims/bulk-review` | Bulk approve/reject | Admin |
| GET | `/admin/claims/dashboard` | Admin dashboard stats | Admin |
| GET | `/admin/claims/weekly-stats` | Weekly statistics | Admin |

### Admin Reports (`/api/admin/reports`)

| Method | Endpoint | Description | Auth |
|--------|----------|-------------|------|
| GET | `/admin/reports/summary` | KPI summary | Admin |
| GET | `/admin/reports/analytics` | Operational analytics | Admin |
| GET | `/admin/reports/trends` | Monthly trends (up to 24 months) | Admin |
| GET | `/admin/reports/category-breakdown` | Per-category analysis | Admin |
| GET | `/admin/reports/top-claimants` | Top claimants ranking | Admin |
| GET | `/admin/reports/export/csv` | Download CSV report | Admin |
| POST | `/admin/reports/email-csv` | Email CSV report | Admin |

### Users & Messaging (`/api/users`)

| Method | Endpoint | Description | Auth |
|--------|----------|-------------|------|
| GET | `/users/me` | Get current user profile | Authenticated |
| GET | `/users/receipts/{filename}` | Download receipt file | Authenticated |
| POST | `/users/claims/{claimId}/messages` | Send message | Authenticated |
| GET | `/users/claims/{claimId}/messages` | Get claim messages | Authenticated |

---

## Business Rules & Validations

| Rule | Details |
|------|---------|
| Monthly claim limit | Total pending + approved claims per month ≤ ₹20,000 |
| Expense categories | `TRAVEL`, `MEALS`, `OFFICE_SUPPLIES`, `OTHER` |
| Amount | Must be > 0, max precision 19 digits, 2 decimal places |
| Expense date | Must be today or in the past |
| Title | Required, max 255 characters |
| Description | Required |
| Receipt file | Optional, max 5 MB, JPEG/PNG/GIF/WebP/PDF only |
| Admin comment | Max 500 characters |
| Editable claims | Only `PENDING` status claims can be updated or deleted |
| Reopenable claims | Only `REJECTED` (non-blocked) claims can request reopen |
| Blocked claims | `REQUEST_FOR_REOPENING` claims rejected twice become `BLOCKED` — no further action |
| Duplicate detection | Same expense type + date + amount rejects as duplicate |
| Review constraints | Only `PENDING` or `REQUEST_FOR_REOPENING` claims can be reviewed |

---

## Extension Features

Beyond the core MVP, the following enhancements have been implemented:

| Feature | Category | Description |
|---------|----------|-------------|
| 2FA/OTP Authentication | Security | Email-based OTP with configurable expiry, max attempts, and on/off toggle |
| Claim Conversations | Collaboration | Scoped messaging between employee and admin per claim |
| Analytics Dashboard | Reporting | SLA aging, approval-time distribution, reopen insights, MoM comparison |
| CSV Export (Stream + Email) | Reporting | Real-time download via `StreamingResponseBody` or async email with attachment |
| Monthly Trend Analysis | Reporting | Up to 24-month trend with claims/amounts/approvals/rejections per month |
| Top Claimants | Reporting | Ranked list of employees by total approved amount |
| Bulk Operations | Efficiency | Batch approve/reject multiple claims in one request |
| Email Notifications | Communication | Async HTML emails on approve/reject with claim details and admin comment |
| Async File Logging | Observability | Logback `AsyncAppender` with rolling file, never blocks request threads |
| Structured Logging | Observability | Comprehensive logging across 29 source files with unique error IDs |
| Docker Deployment | DevOps | Production-grade compose with health checks, resource limits, graceful shutdown |
| Reimbursement Policy Page | UX | Frontend policy viewer showing all business rules |
| Database Indexing | Performance | 15 indexes across 4 tables for optimized query performance |
| N+1 Prevention | Performance | Fetch joins on all list queries via JPA Specifications |
| Connection Pool Tuning | Performance | HikariCP configured with pool size, idle timeout, connection timeout |
| OSIV Disabled | Performance | `spring.jpa.open-in-view=false` to reduce connection hold time |
| Non-root Docker User | Security | Backend container runs as `appuser`, not root |

---

## Testing

### Backend Tests

```bash
cd backend

# Run all tests
./mvnw test

# Run tests with coverage report
./mvnw verify

# View coverage report
open target/site/jacoco/index.html
```

**Test Statistics:**
- **458+ unit tests** across **38 test files**
- **~96% instruction coverage**, **~87% branch coverage**
- Tests cover: controllers, services, security, validation, mappers, DTOs, configuration, exception handling, utilities

### Frontend Tests

```bash
cd frontend

# Run all tests
npm test

# Run with coverage
npm run test:coverage
```

**Test Statistics:**
- **40+ test files** covering views, components, hooks, services, store, router, and utilities

---

## Documentation

| Document | Description |
|----------|-------------|
| [docs/SYSTEM_DESIGN.md](docs/SYSTEM_DESIGN.md) | ER diagram, class diagrams, sequence diagrams, activity diagrams, use case diagram, deployment architecture |
| [docs/WORKFLOWS.md](docs/WORKFLOWS.md) | Detailed workflow descriptions for all business flows |
| [backend/README.md](backend/README.md) | Backend-specific documentation and project structure |
| [frontend/README.md](frontend/README.md) | Frontend-specific documentation and component structure |
