# PulseCheck — Website & API Uptime Monitoring Platform

PulseCheck is a full-stack website and API uptime monitoring platform built with **Java / Spring Boot 3.4**, **React + TypeScript + Tailwind CSS**, **Supabase Auth**, and **Supabase PostgreSQL** with **Flyway** migrations.

---

## Key Features

- **Supabase Auth Integration:** User registration, login, password reset, and session handling via `@supabase/supabase-js` on the frontend; stateless JWT verification (`iss`, `exp`, `aud`, `sub` UUID, signature via JWKS or configured HMAC secret) via Spring Security OAuth2 Resource Server on the backend.
- **Monitor Management:** Add, edit, pause, resume, and soft-delete HTTP/HTTPS monitors with 1-minute or 5-minute intervals and strict per-user ownership checks.
- **SSRF Protection:** `SsrfValidator` blocks `localhost`, private IPv4/IPv6 ranges, link-local / cloud metadata IPs (`169.254.169.254`), CGNAT, and non-HTTP schemes, and revalidates every redirect hop.
- **Automated Monitoring Engine:** `MonitoringScheduler` dispatches due monitors to a bounded thread pool using `java.net.http.HttpClient`, classifying `UP`, `SLOW`, and `DOWN`.
- **History & Uptime Analytics:** Paginated check history, 24h / 7d / 30d uptime calculations, and Recharts response-time charts.
- **Incident Management & Email Alerts:** Automatically opens an incident on outage, resolves it with downtime duration on recovery, and sends non-duplicate DOWN / RECOVERY emails via Spring Boot Mail when SMTP is configured.

---

## Project Structure

```
Pulse Check/
├── backend/                     # Spring Boot 3.4 REST API & Scheduler
├── frontend/                    # React + TypeScript + Vite + Tailwind UI
├── brain/                       # Architecture, database, security & progress docs
├── LEARNING_DOCUMENTATION.md    # Beginner-friendly feature-by-feature guide
├── PROJECT_ARCHITECTURE.md      # System architecture overview
├── API_DOCUMENTATION.md         # REST API endpoints and schemas
├── DATABASE_DOCUMENTATION.md    # PostgreSQL schema and Flyway migrations
└── JAVA_INTERVIEW_REVISION.md   # Interview Q&A grounded in the codebase
```

---

## Environment Variables

### Backend (`backend/.env.example`)
| Variable | Required | Description |
| :--- | :--- | :--- |
| `DATABASE_URL` | Yes | Supabase PostgreSQL JDBC URL (`jdbc:postgresql://db.<ref>.supabase.co:5432/postgres?sslmode=require`) |
| `DATABASE_USERNAME` | Yes | Supabase PostgreSQL username (`postgres`) |
| `DATABASE_PASSWORD` | Yes | Supabase PostgreSQL password |
| `SUPABASE_URL` | Yes | Supabase project URL (`https://<ref>.supabase.co`) used for JWKS & issuer |
| `SUPABASE_JWT_SECRET` | Optional | Only needed if your Supabase project uses the legacy HS256 JWT secret instead of JWKS |
| `SUPABASE_JWT_AUDIENCE` | Optional | Expected JWT audience (default: `authenticated`) |
| `FRONTEND_URL` | Yes | Allowed CORS origin (e.g., `http://localhost:5173` or Vercel URL) |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` | Optional | SMTP credentials for email alerts (monitoring works without them) |

### Frontend (`frontend/.env.example`)
| Variable | Required | Description |
| :--- | :--- | :--- |
| `VITE_API_BASE_URL` | Yes | Backend base URL (e.g., `http://localhost:8080`) |
| `VITE_SUPABASE_URL` | Yes | Supabase project URL (`https://<ref>.supabase.co`) |
| `VITE_SUPABASE_ANON_KEY` | Yes | Supabase public **anon** key (never put service-role keys or DB passwords here) |

> **Important:** Use separate Supabase projects for **development** and **production** so development testing never touches production data.

---

## Running Locally

### 1. Backend
```powershell
cd backend
# Set environment variables from backend/.env.example
.\mvnw.cmd spring-boot:run
```
Flyway will automatically apply `V1__init.sql` and `V2__supabase_auth.sql` to your development Supabase PostgreSQL database on startup.

### 2. Frontend
```powershell
cd frontend
cp .env.example .env
# Fill in VITE_SUPABASE_URL and VITE_SUPABASE_ANON_KEY
npm install
npm run dev
```

---

## Running Automated Tests

```powershell
# Backend unit & integration tests (isolated test profile, no live DB required)
cd backend
.\mvnw.cmd test

# Frontend TypeScript check & production build
cd frontend
npm run build
```

---

## Deployment

- **Database & Auth:** Create a dedicated production Supabase project.
- **Backend (Render):** Deploy `backend/` using [backend/Dockerfile](backend/Dockerfile) and configure the production Supabase `DATABASE_*`, `SUPABASE_URL`, `FRONTEND_URL`, and optional `MAIL_*` environment variables.
- **Frontend (Vercel):** Deploy `frontend/` (includes [frontend/vercel.json](frontend/vercel.json) SPA rewrite) with `VITE_API_BASE_URL`, `VITE_SUPABASE_URL`, and `VITE_SUPABASE_ANON_KEY`.
