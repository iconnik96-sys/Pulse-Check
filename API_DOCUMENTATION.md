# PulseCheck — API Documentation

Base URL: `/api`
Authentication: `Authorization: Bearer <token>` (for protected endpoints)

---

## 1. Health Check

### `GET /api/health`
- **Auth:** Public
- **Response (`200 OK`):**
```json
{
  "status": "UP",
  "service": "pulsecheck-backend",
  "timestamp": "2026-12-02T05:10:00Z"
}
```

---

## 2. Authentication (Supabase Auth + Spring Security Resource Server)

Registration, login, password reset, and session management are handled by **Supabase Auth** in the frontend. The frontend sends the Supabase `access_token` in `Authorization: Bearer <token>`, and Spring Boot validates the JWT signature, issuer, expiration, audience, and `sub` UUID.

### `GET /api/auth/me`
- **Auth:** Supabase Bearer JWT required
- **Behavior:** Resolves the verified Supabase `sub` UUID to the local `users` record (auto-provisioning the local user and default `notification_settings` on first authenticated request).
- **Responses:**
  - `200 OK`: `{ "id": 1, "name": "Nikhil", "email": "nikhil@example.com", "createdAt": "..." }`
  - `401 Unauthorized`: Missing, expired, or invalid Supabase JWT.

---

## 3. Monitors (Bearer JWT Required)

### `GET /api/monitors`
- **Response (`200 OK`):** Array of `MonitorResponse` objects owned by the authenticated user (excluding soft-deleted monitors).

### `POST /api/monitors`
- **Request Body:**
```json
{
  "name": "Production API",
  "url": "https://api.example.com/health",
  "intervalSeconds": 300
}
```
- **Validation:** `intervalSeconds` defaults to `300` if omitted; only `60` or `300` allowed. `url` must be `http`/`https` and pass SSRF checks.
- **Response (`201 Created`):** Created `MonitorResponse`.

### `GET /api/monitors/{id}`
- **Response (`200 OK`):** `MonitorResponse` if owned by current user, else `404 Not Found`.

### `PUT /api/monitors/{id}`
- **Request Body:** Same as `POST /api/monitors`.
- **Response (`200 OK`):** Updated `MonitorResponse`.

### `DELETE /api/monitors/{id}`
- **Response (`204 No Content`):** Soft-deletes the monitor (`deleted_at` set, `current_status = PAUSED`) while preserving historical results and incidents.

### `POST /api/monitors/{id}/pause`
- **Response (`200 OK`):** Sets `currentStatus` to `PAUSED` and stores previous status.

### `POST /api/monitors/{id}/resume`
- **Response (`200 OK`):** Restores previous status (or `PENDING`) and schedules `nextCheckAt` immediately.

---

## 4. Dashboard & Monitoring Analytics (Bearer JWT Required)

### `GET /api/dashboard/summary`
- **Response (`200 OK`):** `{ "totalMonitors": 3, "upCount": 2, "downCount": 1, "slowCount": 0, "pausedCount": 0, "overallUptime24h": 99.12 }` (`overallUptime24h` is `null` if no checks exist).

### `GET /api/monitors/{id}/history?page=0&size=20&range=24h`
- **Query Params:** `page` (default `0`), `size` (default `20`, max `100`), `range` (`24h`, `7d`, `all`).
- **Response (`200 OK`):** `PagedResponse<MonitoringResultResponse>`.

### `GET /api/monitors/{id}/uptime`
- **Response (`200 OK`):** `{ "monitorId": 1, "uptime24h": 99.5, "uptime7d": 99.8, "uptime30d": 99.9, "totalChecks24h": 288, "totalChecks7d": 2016, "totalChecks30d": 8640 }`. Any window with `0` checks returns `null` uptime.

### `GET /api/monitors/{id}/response-times?range=24h`
- **Query Params:** `range` (`24h` or `7d`).
- **Response (`200 OK`):** Chronological array of `{ "checkedAt": "...", "responseTimeMs": 120, "status": "UP" }`.

---

## 5. Incidents (Bearer JWT Required)

### `GET /api/incidents?page=0&size=20&status=ALL`
- **Query Params:** `page`, `size` (max `100`), `status` (`ALL`, `OPEN`, `RESOLVED`).
- **Response (`200 OK`):** `PagedResponse<IncidentResponse>` across all monitors owned by the authenticated user.

### `GET /api/incidents/{id}`
- **Response (`200 OK`):** `IncidentResponse` if the incident's monitor belongs to the current user, else `404 Not Found`.

---

## 6. Settings (Bearer JWT Required)

### `GET /api/settings`
- **Response (`200 OK`):** `{ "name": "...", "email": "...", "emailEnabled": true, "alertOnDown": true, "alertOnRecovery": true, "alertEmail": "...", "mailConfigured": false }`.

### `PUT /api/settings`
- **Request Body:** `{ "name": "...", "emailEnabled": true, "alertOnDown": true, "alertOnRecovery": true, "alertEmail": "..." }`.
- **Response (`200 OK`):** Updated `SettingsResponse`.

*(Password updates and resets are handled via Supabase Auth in the frontend.)*

---

## 7. Public Read-Only Recruiter Demo (No Auth Required)

When `DEMO_USER_EMAIL` is configured on the backend, these `GET` endpoints expose read-only monitoring data for that single showcase account without requiring a JWT:

- `GET /api/demo/dashboard` — Returns `{ configured, summary, monitors, recentIncidents }`.
- `GET /api/demo/monitors/{id}` — Returns `MonitorResponse` (returns `404` for any monitor not owned by the demo account).
- `GET /api/demo/monitors/{id}/uptime` — Returns 24h/7d/30d uptime summary.
- `GET /api/demo/monitors/{id}/response-times?range=24h` — Returns chronological response-time points.
- `GET /api/demo/monitors/{id}/history?page=0&size=15&range=24h` — Returns paginated check history.
