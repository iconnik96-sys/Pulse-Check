package com.pulsecheck.controller;

import com.pulsecheck.dto.monitor.MonitorRequest;
import com.pulsecheck.dto.monitor.MonitorResponse;
import com.pulsecheck.service.MonitorService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/monitors")
public class MonitorController {

    private final MonitorService monitorService;

    public MonitorController(MonitorService monitorService) {
        this.monitorService = monitorService;
    }

    @GetMapping
    public ResponseEntity<List<MonitorResponse>> listMonitors(Authentication authentication) {
        return ResponseEntity.ok(monitorService.listMonitors(authentication));
    }

    @PostMapping
    public ResponseEntity<MonitorResponse> createMonitor(
            @Valid @RequestBody MonitorRequest request,
            Authentication authentication
    ) {
        MonitorResponse created = monitorService.createMonitor(request, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{id}")
    public ResponseEntity<MonitorResponse> getMonitor(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(monitorService.getMonitor(id, authentication));
    }

    @PutMapping("/{id}")
    public ResponseEntity<MonitorResponse> updateMonitor(
            @PathVariable Long id,
            @Valid @RequestBody MonitorRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(monitorService.updateMonitor(id, request, authentication));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMonitor(
            @PathVariable Long id,
            Authentication authentication
    ) {
        monitorService.deleteMonitor(id, authentication);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/pause")
    public ResponseEntity<MonitorResponse> pauseMonitor(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(monitorService.pauseMonitor(id, authentication));
    }

    @PostMapping("/{id}/resume")
    public ResponseEntity<MonitorResponse> resumeMonitor(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(monitorService.resumeMonitor(id, authentication));
    }
}
