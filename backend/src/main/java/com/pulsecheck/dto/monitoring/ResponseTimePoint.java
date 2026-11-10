package com.pulsecheck.dto.monitoring;

import com.pulsecheck.entity.MonitorStatus;

import java.time.Instant;

public record ResponseTimePoint(
        Instant checkedAt,
        Integer responseTimeMs,
        MonitorStatus status
) {
}
