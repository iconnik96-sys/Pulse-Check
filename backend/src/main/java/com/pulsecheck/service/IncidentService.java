package com.pulsecheck.service;

import com.pulsecheck.dto.common.PagedResponse;
import com.pulsecheck.dto.incident.IncidentResponse;
import com.pulsecheck.entity.Incident;
import com.pulsecheck.entity.IncidentStatus;
import com.pulsecheck.entity.Monitor;
import com.pulsecheck.entity.MonitorStatus;
import com.pulsecheck.entity.User;
import com.pulsecheck.exception.ResourceNotFoundException;
import com.pulsecheck.monitoring.CheckOutcome;
import com.pulsecheck.repository.IncidentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class IncidentService {

    public record IncidentTransition(Incident incident, boolean newlyOpened, boolean newlyResolved) {
    }

    private final IncidentRepository incidentRepository;
    private final AuthService authService;

    public IncidentService(IncidentRepository incidentRepository, AuthService authService) {
        this.incidentRepository = incidentRepository;
        this.authService = authService;
    }

    @Transactional
    public Optional<IncidentTransition> handleCheckOutcome(
            Monitor monitor,
            CheckOutcome outcome,
            Instant checkedAt
    ) {
        Optional<Incident> openIncidentOpt = incidentRepository
                .findFirstByMonitorIdAndStatusOrderByStartedAtDesc(monitor.getId(), IncidentStatus.OPEN);

        if (outcome.status() == MonitorStatus.DOWN) {
            if (openIncidentOpt.isPresent()) {
                return Optional.empty();
            }
            Incident incident = new Incident(monitor, checkedAt, outcome.errorMessage());
            Incident saved = incidentRepository.save(incident);
            return Optional.of(new IncidentTransition(saved, true, false));
        }

        // Monitor is UP or SLOW: resolve any existing OPEN incident
        if (openIncidentOpt.isPresent()) {
            Incident openIncident = openIncidentOpt.get();
            openIncident.setStatus(IncidentStatus.RESOLVED);
            openIncident.setResolvedAt(checkedAt);
            long seconds = Math.max(0L, Duration.between(openIncident.getStartedAt(), checkedAt).getSeconds());
            openIncident.setDurationSeconds(seconds);
            Incident saved = incidentRepository.save(openIncident);
            return Optional.of(new IncidentTransition(saved, false, true));
        }

        return Optional.empty();
    }

    @Transactional
    public PagedResponse<IncidentResponse> listIncidents(
            Authentication authentication,
            int page,
            int size,
            String statusFilter
    ) {
        User owner = authService.resolveUser(authentication);
        int boundedSize = Math.min(Math.max(size, 1), 100);
        Pageable pageable = PageRequest.of(Math.max(page, 0), boundedSize);

        Page<Incident> incidentPage;
        if ("OPEN".equalsIgnoreCase(statusFilter)) {
            incidentPage = incidentRepository.findByMonitorUserIdAndStatusOrderByStartedAtDesc(
                    owner.getId(), IncidentStatus.OPEN, pageable);
        } else if ("RESOLVED".equalsIgnoreCase(statusFilter)) {
            incidentPage = incidentRepository.findByMonitorUserIdAndStatusOrderByStartedAtDesc(
                    owner.getId(), IncidentStatus.RESOLVED, pageable);
        } else {
            incidentPage = incidentRepository.findByMonitorUserIdOrderByStartedAtDesc(owner.getId(), pageable);
        }

        List<IncidentResponse> items = new ArrayList<>();
        for (Incident incident : incidentPage.getContent()) {
            items.add(toResponse(incident));
        }

        return new PagedResponse<>(
                items,
                incidentPage.getNumber(),
                incidentPage.getSize(),
                incidentPage.getTotalElements(),
                incidentPage.getTotalPages()
        );
    }

    @Transactional
    public IncidentResponse getIncident(Long incidentId, Authentication authentication) {
        User owner = authService.resolveUser(authentication);
        Incident incident = incidentRepository.findByIdAndMonitorUserId(incidentId, owner.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found."));
        return toResponse(incident);
    }

    private IncidentResponse toResponse(Incident incident) {
        Monitor monitor = incident.getMonitor();
        return new IncidentResponse(
                incident.getId(),
                monitor.getId(),
                monitor.getName(),
                monitor.getUrl(),
                incident.getStatus(),
                incident.getStartedAt(),
                incident.getResolvedAt(),
                incident.getDurationSeconds(),
                incident.getErrorDetails()
        );
    }
}
