package com.pulsecheck.service;

import com.pulsecheck.entity.Monitor;
import com.pulsecheck.entity.MonitorStatus;
import com.pulsecheck.entity.MonitoringResult;
import com.pulsecheck.monitoring.CheckOutcome;
import com.pulsecheck.monitoring.WebsiteChecker;
import com.pulsecheck.repository.MonitorRepository;
import com.pulsecheck.repository.MonitoringResultRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Coordinates executing a single monitor check and persisting its outcome.
 * Network I/O runs outside the database transaction so connection pool threads
 * are never held while waiting on external servers.
 */
@Service
public class MonitoringExecutionService {

    private final MonitorRepository monitorRepository;
    private final MonitoringResultRepository monitoringResultRepository;
    private final WebsiteChecker websiteChecker;
    private final IncidentService incidentService;
    private final NotificationService notificationService;

    public MonitoringExecutionService(
            MonitorRepository monitorRepository,
            MonitoringResultRepository monitoringResultRepository,
            WebsiteChecker websiteChecker,
            IncidentService incidentService,
            NotificationService notificationService
    ) {
        this.monitorRepository = monitorRepository;
        this.monitoringResultRepository = monitoringResultRepository;
        this.websiteChecker = websiteChecker;
        this.incidentService = incidentService;
        this.notificationService = notificationService;
    }

    public void executeMonitorCheck(Long monitorId) {
        Monitor monitor = monitorRepository.findById(monitorId).orElse(null);
        if (monitor == null || monitor.getDeletedAt() != null || monitor.getCurrentStatus() == MonitorStatus.PAUSED) {
            return;
        }

        CheckOutcome outcome = websiteChecker.check(monitor.getUrl());
        recordCheckOutcome(monitorId, outcome);
    }

    @Transactional
    public void recordCheckOutcome(Long monitorId, CheckOutcome outcome) {
        Monitor monitor = monitorRepository.findById(monitorId).orElse(null);
        if (monitor == null || monitor.getDeletedAt() != null || monitor.getCurrentStatus() == MonitorStatus.PAUSED) {
            return;
        }

        Instant now = Instant.now();

        MonitoringResult result = new MonitoringResult(
                monitor,
                now,
                outcome.status(),
                outcome.responseTimeMs(),
                outcome.httpStatusCode(),
                outcome.errorMessage()
        );
        monitoringResultRepository.save(result);

        monitor.setCurrentStatus(outcome.status());
        monitor.setLastCheckedAt(now);
        monitor.setLastResponseTimeMs(outcome.responseTimeMs());
        monitor.setNextCheckAt(now.plusSeconds(monitor.getIntervalSeconds()));
        monitorRepository.save(monitor);

        incidentService.handleCheckOutcome(monitor, outcome, now).ifPresent(transition -> {
            if (transition.newlyOpened()) {
                notificationService.sendDownAlert(transition.incident());
            } else if (transition.newlyResolved()) {
                notificationService.sendRecoveryAlert(transition.incident());
            }
        });
    }
}
