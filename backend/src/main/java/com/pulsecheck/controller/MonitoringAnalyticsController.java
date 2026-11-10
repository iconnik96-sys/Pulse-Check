package com.pulsecheck.controller;

import com.pulsecheck.dto.common.PagedResponse;
import com.pulsecheck.dto.monitoring.DashboardSummaryResponse;
import com.pulsecheck.dto.monitoring.MonitoringResultResponse;
import com.pulsecheck.dto.monitoring.ResponseTimePoint;
import com.pulsecheck.dto.monitoring.UptimeSummaryResponse;
import com.pulsecheck.service.MonitoringAnalyticsService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class MonitoringAnalyticsController {

    private final MonitoringAnalyticsService analyticsService;

    public MonitoringAnalyticsController(MonitoringAnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/dashboard/summary")
    public ResponseEntity<DashboardSummaryResponse> dashboardSummary(Authentication authentication) {
        return ResponseEntity.ok(analyticsService.getDashboardSummary(authentication));
    }

    @GetMapping("/monitors/{id}/history")
    public ResponseEntity<PagedResponse<MonitoringResultResponse>> history(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "24h") String range,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                analyticsService.getHistory(id, authentication, page, size, range)
        );
    }

    @GetMapping("/monitors/{id}/uptime")
    public ResponseEntity<UptimeSummaryResponse> uptime(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(analyticsService.getUptimeSummary(id, authentication));
    }

    @GetMapping("/monitors/{id}/response-times")
    public ResponseEntity<List<ResponseTimePoint>> responseTimes(
            @PathVariable Long id,
            @RequestParam(defaultValue = "24h") String range,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                analyticsService.getResponseTimes(id, authentication, range)
        );
    }
}
