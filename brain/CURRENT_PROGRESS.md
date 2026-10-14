# PulseCheck — Current Progress

## Current Phase
**All Phases (0–12) COMPLETED.**

## Completed Milestones
- [x] Phase 0: `brain/` directory (11 files) and root documentation files created.
- [x] Phase 1: Spring Boot 3.4.5 backend + React/TypeScript/Vite/Tailwind frontend + Flyway `V1__init.sql`.
- [x] Phase 2 + Supabase Migration: `V2__supabase_auth.sql`, Spring Security OAuth2 Resource Server (`JwtDecoder` validating signature, `iss`, `exp`, `aud`, `sub` UUID), `AuthService.resolveUser`, `@supabase/supabase-js` frontend integration.
- [x] Phase 3: `Monitor` CRUD, pause/resume, soft-delete, strict ownership checks.
- [x] Phase 4: `SsrfValidator` & `WebsiteChecker` (`java.net.http.HttpClient`, manual redirects, timeouts, `UP`/`SLOW`/`DOWN`).
- [x] Phase 5: `MonitoringScheduler` (`@Scheduled` + bounded `ExecutorService` + in-flight deduplication) & `MonitoringExecutionService`.
- [x] Phase 6: Paginated check history, 24h/7d/30d uptime calculations, response-time series, `/api/dashboard/summary`.
- [x] Phase 7: `IncidentService` & `IncidentController` (open on `DOWN`, resolve on recovery with duration, no duplicates).
- [x] Phase 8: `NotificationService` (`JavaMailSender` with graceful fallback when unconfigured) & `SettingsController`.
- [x] Phase 9: Complete React SaaS UI (Landing, Login/Reset, Register, Dashboard, Monitors, Add/Edit Monitor, Monitor Details with Recharts, Incidents, Settings).
- [x] Phase 10: Backend tests (`.\mvnw.cmd test` — 26/26 passing) and Frontend build (`npm run build` — passing).
- [x] Phase 11–12: `backend/Dockerfile`, `frontend/vercel.json`, `.gitignore`, `README.md`, and final documentation sync.
