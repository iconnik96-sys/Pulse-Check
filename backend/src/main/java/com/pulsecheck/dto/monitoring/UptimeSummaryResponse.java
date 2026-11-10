package com.pulsecheck.dto.monitoring;

public record UptimeSummaryResponse(
        Long monitorId,
        Double uptime24h,
        Double uptime7d,
        Double uptime30d,
        long totalChecks24h,
        long totalChecks7d,
        long totalChecks30d
) {
}
