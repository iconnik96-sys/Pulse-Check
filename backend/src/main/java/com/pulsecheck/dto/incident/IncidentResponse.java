package com.pulsecheck.dto.incident;

import com.pulsecheck.entity.IncidentStatus;

import java.time.Instant;

public record IncidentResponse(
        Long id,
        Long monitorId,
        String monitorName,
        String monitorUrl,
        IncidentStatus status,
        Instant startedAt,
        Instant resolvedAt,
        Long durationSeconds,
        String errorDetails
) {
}
