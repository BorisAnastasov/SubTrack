# SubTrack

SubTrack is a full-stack personal finance application for tracking recurring subscriptions and upcoming tax obligations. It provides spending summaries, renewal and due-date reminders, CSV exports, currency conversion, account settings, and separate user and administrator experiences.

## Features

- User registration, email verification, login, refresh-token sessions, logout, and password reset
- Subscription management with categories, billing cycles, statuses, next billing dates, filtering, sorting, and CSV export
- Tax-obligation management with due dates, payment status, summaries, and CSV export
- Dashboard views for subscriptions, tax obligations, or both
- Upcoming-renewal and upcoming-tax summaries
- Automatic subscription renewal-date advancement
- Email digests for subscriptions renewing within a configurable number of days
- Preferred currency and light/dark theme settings
- Exchange-rate lookup and currency conversion
- Administrator tools for creating and deleting users and managing application settings

## System Architecture

![SubTrack architecture diagram](docs/architecture-diagram.png)

The React frontend communicates with a Spring Boot REST API. Spring Boot uses PostgreSQL for persistent application data and Redis for caching. The backend also sends transactional email through SMTP and fetches public exchange rates from `open.er-api.com`.

## Technology Stack

| Area | Technology |
| --- | --- |
| Frontend | React 18, React Router, Vite, Tailwind CSS |
| Backend | Java 25, Spring Boot 4, Spring Security, Spring Data JPA |
| Authentication | JWT access tokens and HTTP-only refresh cookies |
| Database | PostgreSQL 16 |
| Cache | Redis 7 |
| Email | Spring Mail / SMTP |
| Build and test | Gradle, Checkstyle, JaCoCo |

## Hosting Platforms

| Component | Hosting platform |
| --- | --- |
| PostgreSQL database | Neon |
| Redis cache | Upstash |
| Spring Boot backend | Render |
| React frontend | Vercel |

## Prerequisites

- JDK 25
- Docker and Docker Compose
- Node.js and npm
- Gradle 9.6 or the included backend Gradle wrapper

## Environment Configuration

Copy the example environment file:

```bash
cp .env.example .env
```

Edit `.env` before starting the application. The repository-root `.env` is loaded by Docker Compose, Spring Boot, and Vite, and is ignored by Git.

Important variables include:

| Variable | Purpose |
| --- | --- |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | PostgreSQL container credentials |
| `DATABASE_URL` | JDBC URL used by Spring Boot |
| `REDIS_URL` | Redis connection URL used by Spring Boot |
| `REDIS_PASSWORD` | Redis password used by Docker Compose |
| `JWT_SECRET` | Secret used to sign access and refresh tokens |
| `JWT_ACCESS_EXPIRATION_MS`, `JWT_REFRESH_EXPIRATION_MS` | Token lifetimes |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_FROM` | SMTP server and sender settings |
| `SENDGRID_API_KEY` | SMTP password/API key |
| `FRONTEND_URL` | Frontend origin used in email links |
| `API_PROXY_TARGET` | Backend target used by the Vite development proxy |
| `VITE_API_BASE_URL` | Optional public API base URL |

Use an SMTP provider and verified sender address for registration, verification, password-reset, and renewal emails.

## Local Development

1. Create and configure `.env` as described above.

2. Start PostgreSQL and Redis:

   ```bash
   docker compose up -d postgres redis
   ```

3. Start the backend:

   ```bash
   cd backend
   ./gradlew bootRun
   ```

   The API listens on `http://localhost:8081` by default.

4. In a separate terminal, start the frontend:

   ```bash
   cd frontend
   npm install
   npm run dev
   ```

   Vite serves the application at `http://localhost:5173` and proxies `/api` requests to `http://localhost:8081`.

## Build and Test

Run the backend test and quality suite:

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