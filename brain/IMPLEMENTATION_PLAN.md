# PulseCheck — Implementation Plan

## 1. Purpose of This File
Defines the 12 sequential phases from planning to deployment and interview prep.

## 2. Roadmap
- **Phase 0:** Planning, brain files, documentation skeletons.
- **Phase 1:** Backend (`backend/`) & Frontend (`frontend/`) scaffolding, PostgreSQL + Flyway `V1__init.sql`, `/api/health`, CORS, `.env.example`, verify full-stack connectivity.
- **Phase 2:** User entity, `NotificationSettings` entity, `JwtService`, `JwtAuthenticationFilter`, `SecurityConfig`, `AuthController` (`/register`, `/login`, `/me`), BCrypt, auth unit/integration tests.
- **Phase 3:** `Monitor` entity, `MonitorController` & `MonitorService`, CRUD + pause/resume + soft delete, strict ownership checks, tests.
- **Phase 4:** `SsrfValidator`, `WebsiteChecker` (`java.net.http.HttpClient`), timeouts, manual redirect validation, `UP`/`DOWN`/`SLOW` classification, unit tests with `HttpServer` / mocked HTTP.
- **Phase 5:** `MonitoringResult` entity, `MonitoringScheduler` (`@Scheduled` + bounded `ExecutorService`), in-flight duplicate prevention, `MonitoringExecutionService`, tests.
- **Phase 6:** History pagination (`24h`, `7d`, `all`), uptime calculation (`24h`, `7d`, `30d`), response-time series, `/api/dashboard/summary`, tests.
- **Phase 7:** `Incident` entity, open on transition to `DOWN`, resolve on recovery with `duration_seconds`, prevent duplicate open incidents, `/api/incidents` endpoints, tests.
- **Phase 8:** `NotificationService` using `JavaMailSender`, `MailConfig` / `mailConfigured` check, DOWN & RECOVERY emails, duplicate notification prevention, `/api/settings` & password change, tests.
- **Phase 9:** Complete React + TypeScript UI: Landing Page, Login, Register, Dashboard, Monitors, Add/Edit Monitor, Monitor Details (charts + history), Incident History, Settings, responsive sidebar & mobile drawer.
- **Phase 10:** Full backend test suite (`mvnw test`), frontend `npm run build` & typecheck, integration verification, security & UI audit, bug fixes.
- **Phase 11:** Production readiness: `Dockerfile` for backend, `render.yaml` / Render & Vercel deployment config, `README.md` with env vars & setup.
- **Phase 12:** Final verification of all docs (`LEARNING_DOCUMENTATION.md`, `PROJECT_ARCHITECTURE.md`, `API_DOCUMENTATION.md`, `DATABASE_DOCUMENTATION.md`, `JAVA_INTERVIEW_REVISION.md`), resume bullets, final report.
