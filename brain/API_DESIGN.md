# PulseCheck — API Design

## 1. Purpose of This File
Defines the REST API contract, authentication headers, standard error format, and endpoints.

## 2. Conventions
- Base path: `/api`
- Content-Type: `application/json`
- Auth header: `Authorization: Bearer <jwt_token>`
- Consistent error response (`ApiErrorResponse`):
```json
{
  "timestamp": "2026-12-02T10:30:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Human-readable error message",
  "path": "/api/monitors",
  "fieldErrors": {
    "url": "Must be a valid http or https URL"
  }
}
```

## 3. Endpoints

### Health
- `GET /api/health` (Public) — Returns `{ "status": "UP", "service": "pulsecheck-backend" }`

### Authentication
- `POST /api/auth/register` (Public) — Registers user, creates default `notification_settings`, returns JWT + user summary.
- `POST /api/auth/login` (Public) — Authenticates credentials, returns JWT + user summary.
- `GET /api/auth/me` (Protected) — Returns current authenticated user profile.

### Dashboard
- `GET /api/dashboard/summary` (Protected) — Returns real aggregated stats for the logged-in user (total, up, down, slow, paused, overallUptime24h, recentIncidents).

### Monitors (Protected, ownership verified)
- `GET /api/monitors` — List user's non-deleted monitors.
- `POST /api/monitors` — Create monitor (validates URL & SSRF, interval 60 or 300).
- `GET /api/monitors/{id}` — Get monitor details.
- `PUT /api/monitors/{id}` — Update monitor name, URL, interval.
- `DELETE /api/monitors/{id}` — Soft-delete monitor (preserves history/incidents).
- `POST /api/monitors/{id}/pause` — Pause monitoring.
- `POST /api/monitors/{id}/resume` — Resume monitoring.

### Monitoring History & Analytics (Protected, ownership verified)
- `GET /api/monitors/{id}/history?page=0&size=20&range=24h` — Paginated check results (`24h`, `7d`, `all`).
- `GET /api/monitors/{id}/uptime` — Returns 24h, 7d, 30d uptime percentages (or `null` if 0 checks) and check counts.
- `GET /api/monitors/{id}/response-times?range=24h` — Response time series for chart (`24h` or `7d`).

### Incidents (Protected, ownership verified)
- `GET /api/incidents?page=0&size=20&status=ALL` — Paginated incidents across user's monitors.
- `GET /api/incidents/{id}` — Incident details.

### Settings (Protected)
- `GET /api/settings` — Returns profile, notification preferences, and `mailConfigured` boolean.
- `PUT /api/settings` — Updates profile name and notification preferences.
- `PUT /api/settings/password` — Changes password after verifying current password.
