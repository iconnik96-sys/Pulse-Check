package com.pulsecheck.dto.demo;

import com.pulsecheck.dto.incident.IncidentResponse;
import com.pulsecheck.dto.monitor.MonitorResponse;
import com.pulsecheck.dto.monitoring.DashboardSummaryResponse;

import java.util.List;

public record DemoDashboardResponse(
        boolean configured,
        DashboardSummaryResponse summary,
        List<MonitorResponse> monitors,
        List<IncidentResponse> recentIncidents
) {
}
