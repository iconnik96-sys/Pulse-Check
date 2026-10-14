# PulseCheck — Product Requirements

## 1. Purpose of This File
Lists the functional and non-functional requirements for PulseCheck MVP.

## 2. Functional Requirements

### 2.1 Landing Page
- Marketing page with navbar, hero section, clear value proposition, feature highlights, "How PulseCheck Works", a live-style UI preview (clearly structured as product preview, not fabricated live user claims), benefits, and footer.
- Buttons: `Get Started`, `Login`, `Explore Features`.
- Fully responsive on desktop, tablet, and mobile.

### 2.2 Authentication
- Register (`name`, `email`, `password`), Login (`email`, `password`), Logout, and Current User (`GET /api/auth/me`).
- BCrypt password hashing; never store or log plain-text passwords.
- Stateless JWT authentication; protected backend endpoints and protected frontend routes.
- Clear validation and meaningful error messages.

### 2.3 Dashboard
- Summary metrics: Total Monitors, Currently UP, Currently DOWN, Currently SLOW, Overall Uptime %.
- Website monitoring list, recent incidents, response-time overview, Quick Add Monitor action.
- Clean empty state when the user has 0 monitors.
- 100% backed by real PostgreSQL data.

### 2.4 Monitor Management
- CRUD for monitors (`name`, `url`, `intervalSeconds` — allowed values: `60` or `300`, default `300`).
- Supported schemes: `http` and `https` only.
- Actions: View details, Edit, Pause, Resume, Delete.
- Strict ownership enforcement: users can only access/modify their own monitors.

### 2.5 Monitoring Engine & Automatic Scheduler
- Spring Scheduler runs periodically (e.g., every 15 seconds) to pick up active monitors where `next_check_at <= now` and `is_checking = false` (or equivalent lock/flag).
- Uses `java.net.http.HttpClient` with configurable connect and request timeouts (e.g., 5s connect, 10s request) and disabled automatic redirects (manual redirect handling with max hops, e.g., 5, revalidating SSRF on every hop).
- Status classification:
  - `UP`: HTTP 2xx–3xx and response time <= slow threshold.
  - `SLOW`: HTTP 2xx–3xx and response time > slow threshold (configurable, default e.g. `2000` ms).
  - `DOWN`: HTTP 4xx–5xx, timeout, DNS error, connection error, or SSRF block.
- One failing monitor must never crash or block the scheduler for other monitors.

### 2.6 Monitoring History & Uptime Calculation
- Store every check in `monitoring_results`: monitor ID, checked_at, status, response_time_ms, http_status_code, error_message.
- Paginated history endpoints + 24h / 7d / 30d uptime calculations.
- Formula: `Uptime % = (Successful Checks / Total Checks) * 100`, where `UP` and `SLOW` count as successful (website responded successfully, even if slow), and `DOWN` counts as failed. If `Total Checks == 0`, return `null` (displayed as `N/A` / `--` in UI, never invented).

### 2.7 Incident Management
- Create an `OPEN` incident when a monitor transitions to `DOWN` (and has no existing `OPEN` incident).
- Resolve the `OPEN` incident when the monitor recovers (`UP` or `SLOW`), setting `resolved_at` and `duration_seconds`.
- Never create duplicate `OPEN` incidents for consecutive `DOWN` checks.
- Dedicated Incident History page + incident detail view.

### 2.8 Email Notifications
- Spring Boot Mail (`JavaMailSender`) configured via environment variables.
- Per-user `notification_settings`: `email_enabled`, `alert_on_down`, `alert_on_recovery`, `alert_email` (defaults to user email or custom).
- Send DOWN email on incident creation; send RECOVERY email on incident resolution.
- Track notification state on incident (`down_notified`, `recovery_notified`) to prevent duplicate emails.
- If SMTP credentials are missing/unconfigured, monitoring still works normally and settings UI truthfully shows that email delivery is not configured.

### 2.9 Settings
- View/update user profile (`name`), notification preferences, change password (verifying current password), and logout.
