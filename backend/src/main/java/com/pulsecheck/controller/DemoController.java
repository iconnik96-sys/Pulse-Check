package com.pulsecheck.controller;

import com.pulsecheck.dto.common.PagedResponse;
import com.pulsecheck.dto.demo.DemoDashboardResponse;
import com.pulsecheck.dto.monitor.MonitorResponse;
import com.pulsecheck.dto.monitoring.MonitoringResultResponse;
import com.pulsecheck.dto.monitoring.ResponseTimePoint;
import com.pulsecheck.dto.monitoring.UptimeSummaryResponse;
import com.pulsecheck.service.DemoService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/demo")
public class DemoController {

    private final DemoService demoService;

    public DemoController(DemoService demoService) {
        this.demoService = demoService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<DemoDashboardResponse> dashboard() {
        return ResponseEntity.ok(demoService.getDemoDashboard());
    }

    @GetMapping("/monitors/{id}")
    public ResponseEntity<MonitorResponse> monitor(@PathVariable Long id) {
        return ResponseEntity.ok(demoService.getDemoMonitor(id));
    }

    @GetMapping("/monitors/{id}/uptime")
    public ResponseEntity<UptimeSummaryResponse> uptime(@PathVariable Long id) {
        return ResponseEntity.ok(demoService.getDemoUptime(id));
    }

    @GetMapping("/monitors/{id}/response-times")
    public ResponseEntity<List<ResponseTimePoint>> responseTimes(
            @PathVariable Long id,
            @RequestParam(defaultValue = "24h") String range
    ) {
        return ResponseEntity.ok(demoService.getDemoResponseTimes(id, range));
    }

    @GetMapping("/monitors/{id}/history")
    public ResponseEntity<PagedResponse<MonitoringResultResponse>> history(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size,
            @RequestParam(defaultValue = "24h") String range
    ) {
        return ResponseEntity.ok(demoService.getDemoHistory(id, page, size, range));
    }
}
