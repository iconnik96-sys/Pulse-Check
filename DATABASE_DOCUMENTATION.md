# PulseCheck — Database Documentation

## Overview
PulseCheck uses PostgreSQL with **Flyway** for versioned schema migrations (`backend/src/main/resources/db/migration/V1__init.sql`). Hibernate is configured with `ddl-auto: validate` so JPA entities must always match the Flyway schema.

## Tables (`V1__init.sql`)

### 1. `users`
| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `BIGSERIAL` | `PRIMARY KEY` | Internal user ID (preserved for all FK relationships) |
| `supabase_user_id` | `UUID` | `UNIQUE` | Verified Supabase Auth `auth.users.id` (`V2__supabase_auth.sql`) |
| `name` | `VARCHAR(100)` | `NOT NULL` | Display name |
| `email` | `VARCHAR(255)` | `NOT NULL UNIQUE` | Login email |
| `password_hash` | `VARCHAR(255)` | `NULL` | Nullable after `V2__supabase_auth.sql` (Supabase Auth manages passwords) |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Creation time |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Last update time |

### 2. `monitors`
| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `BIGSERIAL` | `PRIMARY KEY` | Monitor ID |
| `user_id` | `BIGINT` | `NOT NULL REFERENCES users(id) ON DELETE CASCADE` | Owner user |
| `name` | `VARCHAR(120)` | `NOT NULL` | Friendly monitor name |
| `url` | `VARCHAR(2048)` | `NOT NULL` | Monitored HTTP/HTTPS URL |
| `interval_seconds` | `INTEGER` | `NOT NULL DEFAULT 300` | Check interval (`60` or `300`) |
| `current_status` | `VARCHAR(20)` | `NOT NULL DEFAULT 'PENDING'` | `PENDING`, `UP`, `DOWN`, `SLOW`, `PAUSED` |
| `last_status_before_pause` | `VARCHAR(20)` | `NULL` | Restored when resumed |
| `last_checked_at` | `TIMESTAMPTZ` | `NULL` | Timestamp of last check |
| `next_check_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Next scheduled check |
| `last_response_time_ms` | `INTEGER` | `NULL` | Latest response time |
| `deleted_at` | `TIMESTAMPTZ` | `NULL` | Soft-delete timestamp (preserves history) |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Creation time |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Last update time |

### 3. `monitoring_results`
| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `BIGSERIAL` | `PRIMARY KEY` | Result ID |
| `monitor_id` | `BIGINT` | `NOT NULL REFERENCES monitors(id)` | Target monitor |
| `checked_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Check timestamp |
| `status` | `VARCHAR(20)` | `NOT NULL` | `UP`, `DOWN`, or `SLOW` |
| `response_time_ms` | `INTEGER` | `NULL` | Latency in milliseconds |
| `http_status_code` | `INTEGER` | `NULL` | HTTP status code if received |
| `error_message` | `VARCHAR(500)` | `NULL` | Failure reason if `DOWN` |

### 4. `incidents`
| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `BIGSERIAL` | `PRIMARY KEY` | Incident ID |
| `monitor_id` | `BIGINT` | `NOT NULL REFERENCES monitors(id)` | Affected monitor |
| `status` | `VARCHAR(20)` | `NOT NULL` | `OPEN` or `RESOLVED` |
| `started_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Outage start |
| `resolved_at` | `TIMESTAMPTZ` | `NULL` | Recovery time |
| `duration_seconds` | `BIGINT` | `NULL` | Calculated downtime |
| `error_details` | `VARCHAR(500)` | `NULL` | Initial failure reason |
| `down_notified` | `BOOLEAN` | `NOT NULL DEFAULT FALSE` | DOWN alert sent flag |
| `recovery_notified` | `BOOLEAN` | `NOT NULL DEFAULT FALSE` | RECOVERY alert sent flag |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Creation time |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Last update time |

### 5. `notification_settings`
| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `BIGSERIAL` | `PRIMARY KEY` | Settings ID |
| `user_id` | `BIGINT` | `NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE` | Owner user |
| `email_enabled` | `BOOLEAN` | `NOT NULL DEFAULT TRUE` | Master email toggle |
| `alert_on_down` | `BOOLEAN` | `NOT NULL DEFAULT TRUE` | Notify on outage |
| `alert_on_recovery` | `BOOLEAN` | `NOT NULL DEFAULT TRUE` | Notify on recovery |
| `alert_email` | `VARCHAR(255)` | `NULL` | Optional override email |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Creation time |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Last update time |

## Indexes
- `idx_monitors_user_active` on `monitors(user_id, deleted_at)`
- `idx_monitors_due_check` on `monitors(next_check_at, current_status, deleted_at)`
- `idx_results_monitor_checked` on `monitoring_results(monitor_id, checked_at DESC)`
- `idx_incidents_monitor_status` on `incidents(monitor_id, status)`
- `idx_incidents_started` on `incidents(started_at DESC)`
