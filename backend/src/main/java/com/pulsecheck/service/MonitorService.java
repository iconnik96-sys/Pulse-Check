package com.pulsecheck.service;

import com.pulsecheck.dto.monitor.MonitorRequest;
import com.pulsecheck.dto.monitor.MonitorResponse;
import com.pulsecheck.entity.Monitor;
import com.pulsecheck.entity.MonitorStatus;
import com.pulsecheck.entity.User;
import com.pulsecheck.exception.BadRequestException;
import com.pulsecheck.exception.ResourceNotFoundException;
import com.pulsecheck.monitoring.SsrfValidator;
import com.pulsecheck.repository.MonitorRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class MonitorService {

    private static final int DEFAULT_INTERVAL_SECONDS = 300;

    private final MonitorRepository monitorRepository;
    private final AuthService authService;
    private final SsrfValidator ssrfValidator;

    public MonitorService(
            MonitorRepository monitorRepository,
            AuthService authService,
            SsrfValidator ssrfValidator
    ) {
        this.monitorRepository = monitorRepository;
        this.authService = authService;
        this.ssrfValidator = ssrfValidator;
    }

    @Transactional
    public List<MonitorResponse> listMonitors(Authentication authentication) {
        User owner = authService.resolveUser(authentication);
        List<Monitor> monitors = monitorRepository
                .findAllByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(owner.getId());

        List<MonitorResponse> responses = new ArrayList<>();
        for (Monitor monitor : monitors) {
            responses.add(toResponse(monitor));
        }
        return responses;
    }

    @Transactional
    public MonitorResponse getMonitor(Long monitorId, Authentication authentication) {
        Monitor monitor = getOwnedMonitor(monitorId, authentication);
        return toResponse(monitor);
    }

    @Transactional
    public MonitorResponse createMonitor(MonitorRequest request, Authentication authentication) {
        User owner = authService.resolveUser(authentication);
        URI validatedUri = ssrfValidator.validateAndParse(request.url());
        int interval = resolveInterval(request.intervalSeconds());

        Monitor monitor = new Monitor(
                owner,
                request.name().trim(),
                validatedUri.toString(),
                interval
        );

        Monitor saved = monitorRepository.save(monitor);
        return toResponse(saved);
    }

    @Transactional
    public MonitorResponse updateMonitor(Long monitorId, MonitorRequest request, Authentication authentication) {
        Monitor monitor = getOwnedMonitor(monitorId, authentication);
        URI validatedUri = ssrfValidator.validateAndParse(request.url());
        int interval = resolveInterval(request.intervalSeconds());

        monitor.setName(request.name().trim());
        monitor.setUrl(validatedUri.toString());
        monitor.setIntervalSeconds(interval);

        if (monitor.getCurrentStatus() != MonitorStatus.PAUSED) {
            monitor.setNextCheckAt(Instant.now());
        }

        Monitor updated = monitorRepository.save(monitor);
        return toResponse(updated);
    }

    @Transactional
    public MonitorResponse pauseMonitor(Long monitorId, Authentication authentication) {
        Monitor monitor = getOwnedMonitor(monitorId, authentication);
        if (monitor.getCurrentStatus() != MonitorStatus.PAUSED) {
            monitor.setLastStatusBeforePause(monitor.getCurrentStatus());
            monitor.setCurrentStatus(MonitorStatus.PAUSED);
            monitor = monitorRepository.save(monitor);
        }
        return toResponse(monitor);
    }

    @Transactional
    public MonitorResponse resumeMonitor(Long monitorId, Authentication authentication) {
        Monitor monitor = getOwnedMonitor(monitorId, authentication);
        if (monitor.getCurrentStatus() == MonitorStatus.PAUSED) {
            MonitorStatus restored = monitor.getLastStatusBeforePause() != null
                    ? monitor.getLastStatusBeforePause()
                    : MonitorStatus.PENDING;
            monitor.setCurrentStatus(restored);
            monitor.setLastStatusBeforePause(null);
            monitor.setNextCheckAt(Instant.now());
            monitor = monitorRepository.save(monitor);
        }
        return toResponse(monitor);
    }

    @Transactional
    public void deleteMonitor(Long monitorId, Authentication authentication) {
        Monitor monitor = getOwnedMonitor(monitorId, authentication);
        monitor.setDeletedAt(Instant.now());
        monitor.setCurrentStatus(MonitorStatus.PAUSED);
        monitorRepository.save(monitor);
    }

    @Transactional
    public Monitor getOwnedMonitor(Long monitorId, Authentication authentication) {
        User owner = authService.resolveUser(authentication);
        return monitorRepository.findByIdAndUserIdAndDeletedAtIsNull(monitorId, owner.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Monitor not found."));
    }

    private int resolveInterval(Integer intervalSeconds) {
        if (intervalSeconds == null) {
            return DEFAULT_INTERVAL_SECONDS;
        }
        if (intervalSeconds != 60 && intervalSeconds != 300) {
            throw new BadRequestException("Monitoring interval must be either 60 seconds (1 min) or 300 seconds (5 min).");
        }
        return intervalSeconds;
    }

    public static MonitorResponse toResponse(Monitor monitor) {
        return new MonitorResponse(
                monitor.getId(),
                monitor.getName(),
                monitor.getUrl(),
                monitor.getIntervalSeconds(),
                monitor.getCurrentStatus(),
                monitor.getLastCheckedAt(),
                monitor.getNextCheckAt(),
                monitor.getLastResponseTimeMs(),
                monitor.getCreatedAt(),
                monitor.getUpdatedAt()
        );
    }
}
