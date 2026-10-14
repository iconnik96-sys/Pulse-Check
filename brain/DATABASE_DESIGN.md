# PulseCheck — Database Design

## 1. Purpose of This File
Defines the normalized PostgreSQL schema, relationships, indexes, Flyway migration plan, and deletion policies.

## 2. Tables Overview

### 2.1 `users`
- `id` BIGSERIAL PRIMARY KEY
- `name` VARCHAR(100) NOT NULL
- `email` VARCHAR(255) NOT NULL UNIQUE
- `password_hash` VARCHAR(255) NOT NULL
- `created_at` TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
- `updated_at` TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()

### 2.2 `monitors`
- `id` BIGSERIAL PRIMARY KEY
- `user_id` BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE
- `name` VARCHAR(120) NOT NULL
- `url` VARCHAR(2048) NOT NULL
- `interval_seconds` INTEGER NOT NULL DEFAULT 300 (allowed: 60, 300)
- `current_status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' (`PENDING`, `UP`, `DOWN`, `SLOW`, `PAUSED`)
- `last_status_before_pause` VARCHAR(20) NULL
- `last_checked_at` TIMESTAMP WITH TIME ZONE NULL
- `next_check_at` TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
- `last_response_time_ms` INTEGER NULL
- `deleted_at` TIMESTAMP WITH TIME ZONE NULL (soft-delete to preserve historical results & incidents)
- `created_at` TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
- `updated_at` TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()

### 2.3 `monitoring_results`
- `id` BIGSERIAL PRIMARY KEY
- `monitor_id` BIGINT NOT NULL REFERENCES monitors(id)
- `checked_at` TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
- `status` VARCHAR(20) NOT NULL (`UP`, `DOWN`, `SLOW`)
- `response_time_ms` INTEGER NULL
- `http_status_code` INTEGER NULL
- `error_message` VARCHAR(500) NULL

### 2.4 `incidents`
- `id` BIGSERIAL PRIMARY KEY
- `monitor_id` BIGINT NOT NULL REFERENCES monitors(id)
- `status` VARCHAR(20) NOT NULL (`OPEN`, `RESOLVED`)
- `started_at` TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
- `resolved_at` TIMESTAMP WITH TIME ZONE NULL
- `duration_seconds` BIGINT NULL
- `error_details` VARCHAR(500) NULL
- `down_notified` BOOLEAN NOT NULL DEFAULT FALSE
- `recovery_notified` BOOLEAN NOT NULL DEFAULT FALSE
- `created_at` TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
- `updated_at` TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()

### 2.5 `notification_settings`
- `id` BIGSERIAL PRIMARY KEY
- `user_id` BIGINT NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE
- `email_enabled` BOOLEAN NOT NULL DEFAULT TRUE
- `alert_on_down` BOOLEAN NOT NULL DEFAULT TRUE
- `alert_on_recovery` BOOLEAN NOT NULL DEFAULT TRUE
- `alert_email` VARCHAR(255) NULL
- `created_at` TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
- `updated_at` TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()

## 3. Deletion Behavior (Soft Delete for Monitors)
Requirement: *"Do not delete historical records accidentally when a monitor is deleted. Define and document the intended deletion behavior."*
- Monitors use **soft delete** (`deleted_at` timestamp).
- When a user deletes a monitor, `deleted_at` is set to `NOW()`, and `current_status` is set to `PAUSED`.
- Active monitor queries filter `WHERE deleted_at IS NULL`.
- `monitoring_results` and `incidents` rows are preserved in PostgreSQL for audit/history integrity and are never accidentally wiped by `DELETE /api/monitors/{id}`.

## 4. Indexes
- `idx_monitors_user_id` ON `monitors(user_id)` WHERE `deleted_at IS NULL`
- `idx_monitors_due_check` ON `monitors(next_check_at)` WHERE `deleted_at IS NULL AND current_status <> 'PAUSED'`
- `idx_results_monitor_checked_at` ON `monitoring_results(monitor_id, checked_at DESC)`
- `idx_incidents_monitor_status` ON `incidents(monitor_id, status)`
- `idx_incidents_started_at` ON `incidents(started_at DESC)`
