package com.pulsecheck.dto.monitoring;

import com.pulsecheck.entity.MonitorStatus;

import java.time.Instant;

public record MonitoringResultResponse(
        Long id,
        Instant checkedAt,
        MonitorStatus status,
        Integer responseTimeMs,
        Integer httpStatusCode,
        String errorMessage
) {
}
