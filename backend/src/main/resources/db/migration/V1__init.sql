-- PulseCheck Initial Schema (V1)

CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE TABLE monitors (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name VARCHAR(120) NOT NULL,
    url VARCHAR(2048) NOT NULL,
    interval_seconds INTEGER NOT NULL DEFAULT 300,
    current_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    last_status_before_pause VARCHAR(20),
    last_checked_at TIMESTAMP WITH TIME ZONE,
    next_check_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    last_response_time_ms INTEGER,
    deleted_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE TABLE monitoring_results (
    id BIGSERIAL PRIMARY KEY,
    monitor_id BIGINT NOT NULL REFERENCES monitors(id),
    checked_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    status VARCHAR(20) NOT NULL,
    response_time_ms INTEGER,
    http_status_code INTEGER,
    error_message VARCHAR(500)
);

CREATE TABLE incidents (
    id BIGSERIAL PRIMARY KEY,
    monitor_id BIGINT NOT NULL REFERENCES monitors(id),
    status VARCHAR(20) NOT NULL,
    started_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    resolved_at TIMESTAMP WITH TIME ZONE,
    duration_seconds BIGINT,
    error_details VARCHAR(500),
    down_notified BOOLEAN NOT NULL DEFAULT FALSE,
    recovery_notified BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE TABLE notification_settings (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    email_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    alert_on_down BOOLEAN NOT NULL DEFAULT TRUE,
    alert_on_recovery BOOLEAN NOT NULL DEFAULT TRUE,
    alert_email VARCHAR(255),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

-- Indexes for common queries
CREATE INDEX idx_monitors_user_active ON monitors(user_id, deleted_at);
CREATE INDEX idx_monitors_due_check ON monitors(next_check_at, current_status, deleted_at);
CREATE INDEX idx_results_monitor_checked ON monitoring_results(monitor_id, checked_at DESC);
CREATE INDEX idx_incidents_monitor_status ON incidents(monitor_id, status);
CREATE INDEX idx_incidents_started ON incidents(started_at DESC);
