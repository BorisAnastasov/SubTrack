# SubTrack

**SubTrack** is a full-stack personal finance app for keeping recurring subscriptions and upcoming tax obligations organized in one place.

It combines a clean React dashboard, a secured Spring Boot REST API, PostgreSQL persistence, Redis caching, and SMTP email notifications.

## What you can do

### Subscriptions

- Add subscriptions with name, price, currency, billing cycle, start date, next billing date, category, payment method, and notes
- Create custom categories with your own colors
- Track active and canceled subscriptions
- Filter and sort subscriptions by search term, category, status, billing cycle, and date range
- See upcoming renewals, spending summaries, and spending totals in a preferred currency
- Export subscriptions to CSV
- Override renewal reminder timing for individual subscriptions

### Tax obligations

- Add, edit, and remove tax obligations
- Record due dates and mark obligations as paid or unpaid
- View monthly and annual unpaid totals
- Find upcoming deadlines and the largest unpaid obligations
- Filter, sort, search, and export obligations to CSV

### Dashboard and preferences

- Switch between subscription, tax, or combined dashboard views
- Choose a preferred currency for spending summaries
- Convert amounts with live exchange rates
- Use light or dark theme across the application
- Enable renewal digest emails and choose how many days in advance they are sent
- Read built-in financial and organization tips

### Accounts and security

- Register and verify an email address
- Sign in with JWT access tokens and HTTP-only refresh cookies
- Refresh sessions automatically and revoke refresh tokens during logout
- Reset a forgotten password through email
- Restore sessions securely across the app
- Receive dedicated 403, 404, 500, and 503 error pages
- Access role-based user and administrator experiences

### Administration

- View all users
- Create users and assign the appropriate role
- Delete users while preventing removal of the last administrator
- Manage administrator theme preferences

## Application preview

![SubTrack architecture diagram](docs/architecture.png)

## How it works

```text
React + Vite frontend
        |
        | REST API
        v
Spring Boot backend ---- Spring Security / JWT
        |
        +---- PostgreSQL: users, subscriptions, taxes, categories, tokens
        |
        +---- Redis: exchange-rate caching
        |
        +---- SMTP: verification, password reset, and renewal emails
        |
        +---- open.er-api.com: exchange-rate data
```

Scheduled background jobs keep data current:

- Subscription billing dates advance automatically at the configured renewal time
- Renewal digest emails are sent before active subscriptions renew
- Exchange rates are cached in Redis to reduce provider requests

## Technology stack

| Area | Technology |
| --- | --- |
| Frontend | React 18, React Router 6, Vite, Tailwind CSS |
| Backend | Java 25, Spring Boot 4, Spring Security, Spring Data JPA |
| Authentication | JWT access tokens and HTTP-only refresh cookies |
| Database | PostgreSQL 16 |
| Cache | Redis 7 |
| Email | Spring Mail / SMTP |
| Exchange rates | open.er-api.com |
| Build and quality | Gradle, Checkstyle, JaCoCo |

## Hosting

| Component | Platform |
| --- | --- |
| PostgreSQL | Neon |
| Redis | Upstash |
| Spring Boot API | Render |
| React frontend | Vercel |

## Project structure

```text
SubTrack/
├── backend/
│   ├── src/main/java/com/subtrack/
│   │   ├── controller/       # REST endpoints
│   │   ├── service/          # Business and scheduled jobs
│   │   ├── entity/           # JPA models
│   │   ├── repository/       # Database access
│   │   ├── security/         # JWT and authentication
│   │   └── dto/              # Requests and responses
│   └── src/test/             # Backend unit and integration tests
├── frontend/src/
│   ├── account/              # Dashboard, subscriptions, taxes, and settings
│   ├── admin/                # User and admin settings
│   ├── auth/                 # Login and recovery flows
│   ├── components/           # Shared UI components
│   └── errors/               # Error pages
├── docs/                     # Documentation assets
└── docker-compose.yml        # Local PostgreSQL and Redis
```

## Prerequisites

- JDK 25
- Docker and Docker Compose
- Node.js and npm
- Gradle 9.6 or the included backend Gradle wrapper

## Environment configuration

Create the local environment file:

```bash
cp .env.example .env
```

The repository-root `.env` is loaded by Docker Compose, Spring Boot, and Vite.

| Variable group | Purpose |
| --- | --- |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | PostgreSQL container credentials |
| `DATABASE_URL` | JDBC URL used by Spring Boot |
| `REDIS_URL`, `REDIS_PASSWORD` | Redis connection and authentication |
| `JWT_SECRET`, `JWT_ACCESS_EXPIRATION_MS`, `JWT_REFRESH_EXPIRATION_MS` | Access and refresh token configuration |
| `JWT_COOKIE_SECURE` | HTTPS-only refresh cookie mode |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_FROM` | SMTP server and sender |
| `SENDGRID_API_KEY` | SMTP/API password |
| `FRONTEND_URL` | Base URL used in email links |
| `API_PROXY_TARGET` | Backend target used by Vite locally |
| `VITE_API_BASE_URL` | Optional public API base URL |

Use a real SMTP provider and verified sender address for registration, verification, password reset, and renewal emails.

## Run locally

1. Configure `.env`:

   ```bash
   cp .env.example .env
   ```

2. Start PostgreSQL and Redis:

   ```bash
   docker compose up -d postgres redis
   ```

3. Start the backend:

   ```bash
   cd backend
   ./gradlew bootRun
   ```

   The API runs at `http://localhost:8081`.

4. Start the frontend in another terminal:

   ```bash
   cd frontend
   npm install
   npm run dev
   ```

   Open `http://localhost:5173`. Vite proxies `/api` requests to the backend.

On a fresh database, the backend seeds the `demo@subtrack.com` account with password
`password123`. Its sample data includes 32 subscriptions and 28 tax obligations, with
multiple billing cycles, currencies, statuses, and past and upcoming payment dates.
Seeded records are added when missing; existing user data is not deleted.

## Build and test

Run backend tests and quality checks:

```bash
cd backend
./gradlew check
```

Build the backend executable:

```bash
cd backend
./gradlew bootJar
```

The generated JAR is `backend/build/libs/app.jar`.

Build the frontend:

```bash
cd frontend
npm run build
```
