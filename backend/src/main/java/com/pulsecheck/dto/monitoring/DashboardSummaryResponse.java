package com.pulsecheck.dto.monitoring;

public record DashboardSummaryResponse(
        long totalMonitors,
        long upCount,
        long downCount,
        long slowCount,
        long pausedCount,
        Double overallUptime24h
) {
}
