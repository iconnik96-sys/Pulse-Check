# PulseCheck — Learning Documentation

This document explains every implemented feature of **PulseCheck** in beginner-friendly language for Java Backend / Full Stack Developer interview preparation.

> **Rule:** Only features that have actually been implemented and tested are documented here. Every class name, method name, annotation, and file path matches the real codebase.

---

## 1. Project Foundation & Health Check (Phase 1)

### What It Does & Why It Is Required
Sets up the Spring Boot backend, Flyway database migrations, CORS configuration, React + TypeScript frontend, and a public `/api/health` endpoint so we can verify that the backend, database, and frontend are wired together cleanly.

### Key Classes & Files
- `PulseCheckApplication` (`backend/src/main/java/com/pulsecheck/PulseCheckApplication.java`): Entry point annotated with `@SpringBootApplication` and `@EnableScheduling`.
- `HealthController` (`backend/src/main/java/com/pulsecheck/controller/HealthController.java`): Exposes `GET /api/health` returning `{ status, service, timestamp }`.
- `CorsConfig` (`backend/src/main/java/com/pulsecheck/config/CorsConfig.java`): Configures `CorsConfigurationSource` so the React frontend (`http://localhost:5173` in dev, Vercel URL in prod) can call `/api/**`.
- `V1__init.sql` (`backend/src/main/resources/db/migration/V1__init.sql`): Flyway migration creating all 5 PostgreSQL tables and indexes.

### Why Flyway + `ddl-auto: validate`?
In real production apps, letting Hibernate auto-modify tables (`ddl-auto: update`) is risky. Flyway applies versioned SQL scripts (`V1__init.sql`) deterministically, and Hibernate's `validate` mode verifies at startup that our Java `@Entity` classes match the database schema.

---

## 2. Authentication & Supabase JWT Security (Phase 2 + Migration)

### 1. What the Feature Does
Uses **Supabase Auth** in the React frontend for registration, login, session persistence, and password resets, while Spring Boot acts as an **OAuth2 Resource Server** that verifies Supabase-issued JWTs and maps the verified `sub` UUID to our local `users` table.

### 2. How It Works Internally
1. **Frontend Session:** `AuthContext` (`frontend/src/context/AuthContext.tsx`) calls `@supabase/supabase-js` (`signInWithPassword`, `signUp`, `signOut`, `resetPasswordForEmail`, `updateUser`).
2. **Bearer Token:** `apiRequest` (`frontend/src/api/client.ts`) reads `supabase.auth.getSession()` and attaches `Authorization: Bearer <access_token>`.
3. **Backend Verification:** `SecurityConfig.jwtDecoder` (`backend/src/main/java/com/pulsecheck/config/SecurityConfig.java`) validates signature (via JWKS or configured HMAC secret), `exp`, `iss`, `aud` (`authenticated`), and that `sub` is a valid UUID.
4. **Local User Resolution:** `AuthService.resolveUser` (`backend/src/main/java/com/pulsecheck/service/AuthService.java`) looks up `UserRepository.findBySupabaseUserId(uuid)` and auto-provisions the local `users` + `notification_settings` rows on first authenticated request.

### 3. Interview Questions & Answers
- **Q: Why keep an internal `users.id` (`BIGSERIAL`) alongside `supabase_user_id` (`UUID`)?**
  - **A:** Keeping `users.id` preserves all foreign keys (`monitors.user_id`, `notification_settings.user_id`) and decouples internal relational joins from external auth provider identifiers.
- **Q: Why does Spring Boot still enforce ownership if Supabase Auth handles login?**
  - **A:** Authentication only proves *who* the caller is. Spring Boot connects to PostgreSQL with backend credentials, so every query (`findByIdAndUserIdAndDeletedAtIsNull`) must still enforce *authorization* so users cannot access other users' monitors or incidents.

---

## 3. Monitor Management & Ownership (Phase 3)

### 1. What the Feature Does
Allows authenticated users to create, list, view, update, pause, resume, and soft-delete website/API monitors, while strictly preventing users from accessing or modifying monitors owned by other users.

### 2. How It Works Internally
- **Ownership Enforcement:** Every lookup goes through `MonitorService.getOwnedMonitor(monitorId, userEmail)`, which resolves the logged-in `User` and calls `monitorRepository.findByIdAndUserIdAndDeletedAtIsNull(monitorId, owner.getId())`. If not found (or owned by another user), it throws `ResourceNotFoundException` (`404 Not Found`), avoiding leaking whether another user's monitor ID exists.
- **URL & Interval Validation:** `SsrfValidator.validateAndParse(url)` ensures only `http`/`https` URLs pointing to public addresses are accepted. `MonitorService.resolveInterval` restricts intervals to `60` or `300` seconds (defaulting to `300`).
- **Soft Delete:** `MonitorService.deleteMonitor` sets `deletedAt = Instant.now()` and `currentStatus = MonitorStatus.PAUSED` rather than deleting the row, preserving `monitoring_results` and `incidents` history.
- **Pause / Resume:** Pausing saves the current status into `lastStatusBeforePause` and sets `currentStatus = PAUSED`; resuming restores `lastStatusBeforePause` (or `PENDING`) and sets `nextCheckAt = Instant.now()`.

### 3. Important Classes & Annotations
- `Monitor`, `MonitorStatus` (`@Entity`, `@ManyToOne(fetch = FetchType.LAZY)`, `@Enumerated(EnumType.STRING)`)
- `MonitorRepository` (`JpaRepository`)
- `MonitorService` (`@Service`, `@Transactional`, `@Transactional(readOnly = true)`)
- `MonitorController` (`@RestController`, `@RequestMapping("/api/monitors")`, `@Valid`, `Authentication`)
- `SsrfValidator` (`@Component`, `InetAddress.getAllByName`)

### 4. Interview Questions & Answers
- **Q: Why use `FetchType.LAZY` on `@ManyToOne` in `Monitor`?**
  - **A:** By default `@ManyToOne` is `EAGER`, which loads the `User` row every time a `Monitor` is queried even when not needed. `LAZY` avoids unnecessary joins/queries.
- **Q: Why return `404` instead of `403` when accessing another user's monitor?**
  - **A:** Returning `404` prevents an attacker from enumerating valid monitor IDs belonging to other users.

---

## 4. Website Monitoring Engine & SSRF Protection (Phase 4)

### 1. What the Feature Does
Performs real HTTP/HTTPS checks against monitored URLs using `java.net.http.HttpClient`, measures response time in milliseconds, classifies the outcome as `UP`, `SLOW`, or `DOWN`, and blocks Server-Side Request Forgery (SSRF) attempts.

### 2. How It Works Internally
1. `SsrfValidator.validateAndParse(url)` checks that the scheme is `http` or `https`, rejects internal hostnames (`localhost`, `.local`, `.internal`, `metadata.google.internal`), resolves DNS via `InetAddress.getAllByName`, and rejects loopback, private/site-local, link-local (`169.254.0.0/16`), CGNAT (`100.64.0.0/10`), multicast, and IPv6 unique-local (`fc00::/7`) addresses.
2. `WebsiteChecker.check(url)` builds a `java.net.http.HttpClient` with `connectTimeout` and `Redirect.NEVER`.
3. It sends a `GET` request with `requestTimeout` and measures elapsed time using `System.nanoTime()`.
4. If the server responds with a redirect (`301/302/303/307/308`), `WebsiteChecker` resolves the `Location` header and re-runs `SsrfValidator.validateAndParse` before following up to `maxRedirects` hops.
5. Status rules:
   - `2xx–3xx` (non-redirect) and `elapsed <= slowThresholdMs` -> `UP`
   - `2xx–3xx` (non-redirect) and `elapsed > slowThresholdMs` -> `SLOW`
   - `4xx–5xx`, timeout (`HttpTimeoutException`), connection error (`IOException`), or SSRF block -> `DOWN`

### 3. Interview Questions & Answers
- **Q: Why disable automatic redirects (`Redirect.NEVER`) in `HttpClient`?**
  - **A:** An attacker could register a public URL that returns `302 Location: http://169.254.169.254/latest/meta-data/`. Handling redirects manually lets us run `SsrfValidator` on every redirect target.
- **Q: Why use `System.nanoTime()` instead of `System.currentTimeMillis()` for measuring response time?**
  - **A:** `System.nanoTime()` is monotonic and unaffected by system wall-clock adjustments (NTP syncs), making elapsed duration measurements accurate.

---

## 5. Automatic Scheduled Monitoring (Phase 5)

### 1. What the Feature Does
Periodically scans PostgreSQL for active monitors whose `nextCheckAt` has arrived, runs HTTP checks concurrently using a bounded thread pool, and saves every check result into `monitoring_results`.

### 2. How It Works Internally
1. `MonitoringScheduler.runDueChecks()` runs on a fixed delay (`@Scheduled(fixedDelayString = "${pulsecheck.monitoring.scheduler-delay-ms:15000}")`).
2. It queries `MonitorRepository.findAllByDeletedAtIsNullAndCurrentStatusNotAndNextCheckAtLessThanEqual(MonitorStatus.PAUSED, Instant.now())`.
3. To prevent overlapping checks on the same monitor, `inFlightMonitorIds` (`ConcurrentHashMap.newKeySet()`) tracks currently running monitor IDs.
4. Each due monitor is submitted to a bounded `ExecutorService` (`Executors.newFixedThreadPool`) so slow websites do not block other monitors.
5. `MonitoringExecutionService.executeMonitorCheck` performs the HTTP call outside any database transaction, then calls `@Transactional recordCheckOutcome` to save `MonitoringResult` and update `Monitor.currentStatus`, `lastCheckedAt`, `lastResponseTimeMs`, and `nextCheckAt`.

### 3. Single-Instance Limitation
The `inFlightMonitorIds` set coordinates concurrency within one JVM. Running multiple backend instances simultaneously would require a database lock (e.g., ShedLock or `SELECT ... FOR UPDATE SKIP LOCKED`) to avoid duplicate checks across instances.

---

## 6. Monitoring History, Uptime & Analytics (Phase 6)

### 1. What the Feature Does
Provides paginated check history, 24h/7d/30d uptime percentages, chronological response-time points for charts, and aggregated dashboard statistics.

### 2. Uptime Calculation & Limitations
- Formula: `Uptime % = (Successful Checks / Total Checks) * 100`.
- `UP` and `SLOW` both count as successful because the service responded with HTTP 2xx–3xx.
- When `Total Checks == 0`, the backend returns `null` (rendered as `--` in the UI) instead of inventing `100%` or `0%`.
- **Limitation of check-count-based uptime:** It assumes checks are evenly spaced. If a monitor is paused or an interval changes from 5m to 1m, 1-minute checks carry more weight per hour than 5-minute checks. Time-weighted uptime is a future enhancement.

---

## 7. Incident Management (Phase 7)

### 1. What the Feature Does
Automatically opens an incident when a monitor goes `DOWN` and resolves it with a calculated downtime duration when the monitor recovers (`UP` or `SLOW`).

### 2. Duplicate Prevention
`IncidentService.handleCheckOutcome` checks `incidentRepository.findFirstByMonitorIdAndStatusOrderByStartedAtDesc(monitorId, IncidentStatus.OPEN)`. If an `OPEN` incident already exists and the monitor is still `DOWN`, no duplicate incident is created. When the monitor recovers, that `OPEN` incident is updated to `RESOLVED` with `resolvedAt` and `durationSeconds = Duration.between(startedAt, checkedAt).getSeconds()`.

---

## 8. Email Notifications & Settings (Phase 8)

### 1. What the Feature Does
Sends email alerts when a monitor goes `DOWN` or recovers, while allowing users to manage their profile name, alert preferences, and password in Settings.

### 2. Graceful Degradation & Duplicate Prevention
- `NotificationService` injects `ObjectProvider<JavaMailSender>` and checks `isMailConfigured()` (`mailSender != null` and `spring.mail.host` non-blank).
- If SMTP is unconfigured, monitoring continues normally and `SettingsResponse.mailConfigured` returns `false` so the UI displays a truthful status.
- `Incident.downNotified` and `Incident.recoveryNotified` are only set to `true` after `mailSender.send(...)` succeeds, preventing duplicate emails for the same incident.

---

## 9. Live Dashboard Polling & Clock (Frontend)

### 1. What the Feature Does
Automatically refreshes monitor statuses, response times, uptime percentages, and recent incidents every 5 seconds without reloading the page, while updating a live clock and relative `"Checked Xs ago"` labels every second.

### 2. How It Works Internally
- `useLivePolling` (`frontend/src/hooks/useLivePolling.ts`): Runs a 5-second `setInterval`, prevents overlapping requests via `inFlightRef`, pauses when `document.visibilityState === 'hidden'`, retains last-known data on network errors, and cleans up intervals/listeners on unmount.
- `useLiveClock` (`frontend/src/hooks/useLiveClock.ts`): Updates `nowMs` every 1 second while the tab is visible.
- `mergeChartPoints` (`frontend/src/utils/format.ts`): Deduplicates by `checkedAt` so new check points append cleanly to Recharts without losing historical data.
- `LiveStatusBar` (`frontend/src/components/LiveStatusBar.tsx`): Displays `LIVE` / `Paused` / `Reconnecting`, last updated time, and the live clock.
