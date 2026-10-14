# PulseCheck — Project Architecture

## 1. Overview
PulseCheck is a Website & API Uptime Monitoring Platform built with:
- **Backend:** Java, Spring Boot 3.4.5, Spring Web, Spring Data JPA, Spring Security (OAuth2 Resource Server), Spring Scheduler, Spring Boot Mail, Flyway
- **Database:** Supabase PostgreSQL (`V1__init.sql` + `V2__supabase_auth.sql`)
- **Authentication:** Supabase Auth (`@supabase/supabase-js` on frontend) + Spring Security `JwtDecoder` on backend
- **Frontend:** React, TypeScript, Vite, Tailwind CSS, Recharts, Lucide React

## 2. Authentication & Ownership Flow
1. Frontend authenticates users via Supabase Auth (`supabase.auth.signUp`, `signInWithPassword`, `resetPasswordForEmail`, `updateUser`).
2. Frontend attaches the Supabase `access_token` as `Authorization: Bearer <token>` on every `/api/**` request.
3. `SecurityConfig.jwtDecoder` verifies the JWT signature (via Supabase JWKS or configured HS256 secret), `iss`, `exp`, `aud` (`authenticated`), and `sub` (UUID).
4. `AuthService.resolveUser` maps the verified `sub` UUID to the local `users` row (`users.supabase_user_id`), auto-provisioning the local profile and default `notification_settings` on first login.
5. Every monitor, history, uptime, incident, and settings query scopes access by `user.getId()` (`monitors.user_id`), never trusting client-supplied user IDs.

## 3. Backend Package Layout
- `com.pulsecheck.config`: `SecurityConfig`, `CorsConfig`, `SchedulingConfig`
- `com.pulsecheck.controller`: `HealthController`, `AuthController`, `MonitorController`, `MonitoringAnalyticsController`, `IncidentController`, `SettingsController`
- `com.pulsecheck.service`: `AuthService`, `MonitorService`, `MonitoringExecutionService`, `MonitoringAnalyticsService`, `IncidentService`, `NotificationService`, `SettingsService`
- `com.pulsecheck.monitoring`: `SsrfValidator`, `WebsiteChecker`, `CheckOutcome`
- `com.pulsecheck.scheduler`: `MonitoringScheduler`
- `com.pulsecheck.entity` & `com.pulsecheck.repository`: `User`, `Monitor`, `MonitoringResult`, `Incident`, `NotificationSettings`
- `com.pulsecheck.exception`: `GlobalExceptionHandler` & `ApiErrorResponse`

## 4. Live Dashboard Polling Architecture (Frontend)
- **Lightweight Polling (`useLivePolling`):** Polls existing read-only backend APIs every 5 seconds via `setInterval` with zero WebSockets/Kafka/Redis overhead and zero extra backend DB writes.
- **In-Flight & Visibility Guards:** Uses a `useRef` in-flight lock to prevent overlapping requests, pauses polling when `document.visibilityState === 'hidden'`, and refreshes immediately when the tab becomes visible.
- **Live Clock & Relative Time (`useLiveClock`):** Ticks every 1 second while visible to update the header clock and relative `"Checked Xs ago"` labels.
- **Incremental Chart Updates (`mergeChartPoints`):** Appends newly fetched `ResponseTimePoint` entries keyed by `checkedAt`, preventing duplicate points and preserving historical chart data.
