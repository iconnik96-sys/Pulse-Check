package com.pulsecheck.controller;

import com.pulsecheck.dto.common.PagedResponse;
import com.pulsecheck.dto.incident.IncidentResponse;
import com.pulsecheck.service.IncidentService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/incidents")
public class IncidentController {

    private final IncidentService incidentService;

    public IncidentController(IncidentService incidentService) {
        this.incidentService = incidentService;
    }

    @GetMapping
    public ResponseEntity<PagedResponse<IncidentResponse>> listIncidents(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "ALL") String status,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                incidentService.listIncidents(authentication, page, size, status)
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<IncidentResponse> getIncident(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(incidentService.getIncident(id, authentication));
    }
}
