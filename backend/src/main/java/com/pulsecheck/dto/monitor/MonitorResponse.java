package com.pulsecheck.dto.monitor;

import com.pulsecheck.entity.MonitorStatus;

import java.time.Instant;

public record MonitorResponse(
        Long id,
        String name,
        String url,
        int intervalSeconds,
        MonitorStatus currentStatus,
        Instant lastCheckedAt,
        Instant nextCheckAt,
        Integer lastResponseTimeMs,
        Instant createdAt,
        Instant updatedAt
) {
}
