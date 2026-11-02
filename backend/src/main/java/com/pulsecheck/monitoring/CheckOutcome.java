package com.pulsecheck.monitoring;

import com.pulsecheck.entity.MonitorStatus;

public record CheckOutcome(
        MonitorStatus status,
        Integer responseTimeMs,
        Integer httpStatusCode,
        String errorMessage
) {
}
