# Employee Expense Reimbursement System — Frontend

Vue 3 single-page application for the Employee Expense Reimbursement System. Provides a responsive UI for employees to submit and track expense claims, and for admins to review, approve/reject, and generate reports.

## Tech Stack

- **Vue 3** — Reactive UI framework (Composition API + `<script setup>`)
- **TypeScript** — Type-safe JavaScript
- **Vite** — Build tool & dev server (HMR)
- **Vue Router** — Client-side routing with navigation guards
- **Vuex** — Centralized state management
- **Tailwind CSS** — Utility-first CSS framework
- **shadcn-vue** — Accessible UI component library (Radix primitives)
- **Lucide Icons** — Icon library
- **Jest** — Unit testing framework
- **NGINX** — Production static file server (Docker)

## Features

### Employee Views
- **Dashboard** — Personal stats (pending/approved/rejected counts and amounts), 7-month trend chart, quick actions
- **Claims Table** — Paginated list with advanced filters (status, category, amount range, date range, search), sortable columns
- **Expense Form** — Create/edit claims with receipt upload (drag and drop), real-time validation
- **Claim Details Drawer** — Slide-out panel with full claim info and receipt preview
- **Claim Conversation** — Per-claim messaging with admin
- **CSV Export** — Export own claims as CSV via email

### Admin Views
- **Admin Dashboard** — Global KPI stats with animated counters and weekly sparkline charts
- **Admin Claims** — All claims across employees with advanced filtering and bulk operations
- **Focus Review** — Detailed single-claim review with approve/reject actions and comment input
- **Admin Reports** — Analytics dashboard, monthly trends, category breakdown, top claimants, CSV export/email
- **Admin Conversation** — Reply to employee messages on claims

### Shared Components
- **Landing Page** — Hero section, features showcase, process flow, conversation demo, stats, FAQ, CTA
- **Login/Register** — JWT authentication with 2FA/OTP support
- **Reimbursement Policy** — Policy rules viewer
- **App Sidebar** — Responsive navigation with role-based menu items
- **Status Badge** — Color-coded claim status indicators

## Project Structure

```
src/
├── App.vue                     # Root component
├── main.ts                     # App initialization (Vue, Router, Vuex)
├── views/                      # Page-level components (10 views)
├── components/                 # Reusable components
│   ├── admin/                  # Admin-specific components
│   ├── landing/                # Landing page sections
│   └── ui/                     # shadcn-vue primitives
├── services/api.ts             # Backend API service
├── store/index.ts              # Vuex store (auth state)
├── router/index.ts             # Routes with role-based guards
├── lib/                        # Utilities (API client, auth, formatters)
├── hooks/                      # Vue composables
└── tests/                      # Jest unit tests (40+ files)
```

## Getting Started

### Prerequisites
- **Node.js 18+** and **npm 9+**

### Development

```bash
npm install     # Install dependencies
npm run dev     # Start dev server at http://localhost:5173
```

### Build and Test

```bash
npm run build         # Production build to dist/
npm test              # Run all tests
npm run test:coverage # Tests with coverage
npm run lint          # ESLint
```

## Environment Variables

| Variable | Default | Description |
|----------|---------|-------------|
| `VITE_API_BASE_URL` | `http://localhost:8080/api` | Backend API base URL |

## Docker

Multi-stage build: Node.js builds the app, then NGINX serves the static files.
NGINX proxies `/api/*` to the backend and supports HTML5 history mode.
