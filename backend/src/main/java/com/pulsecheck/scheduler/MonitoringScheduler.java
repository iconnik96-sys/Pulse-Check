package com.pulsecheck.scheduler;

import com.pulsecheck.entity.Monitor;
import com.pulsecheck.entity.MonitorStatus;
import com.pulsecheck.repository.MonitorRepository;
import com.pulsecheck.service.MonitoringExecutionService;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Periodically finds active monitors whose nextCheckAt has arrived and
 * dispatches them to a bounded thread pool, preventing overlapping checks
 * for the same monitor within a single backend instance.
 */
@Component
public class MonitoringScheduler {

    private static final Logger log = LoggerFactory.getLogger(MonitoringScheduler.class);

    private final MonitorRepository monitorRepository;
    private final MonitoringExecutionService executionService;
    private final ExecutorService executorService;
    private final Set<Long> inFlightMonitorIds = ConcurrentHashMap.newKeySet();

    public MonitoringScheduler(
            MonitorRepository monitorRepository,
            MonitoringExecutionService executionService,
            @Value("${pulsecheck.monitoring.scheduler-pool-size:5}") int poolSize
    ) {
        this.monitorRepository = monitorRepository;
        this.executionService = executionService;
        this.executorService = Executors.newFixedThreadPool(Math.max(1, poolSize));
    }

    @Scheduled(fixedDelayString = "${pulsecheck.monitoring.scheduler-delay-ms:15000}")
    public void runDueChecks() {
        List<Monitor> dueMonitors = monitorRepository
                .findAllByDeletedAtIsNullAndCurrentStatusNotAndNextCheckAtLessThanEqual(
                        MonitorStatus.PAUSED,
                        Instant.now()
                );

        for (Monitor monitor : dueMonitors) {
            Long monitorId = monitor.getId();
            if (!inFlightMonitorIds.add(monitorId)) {
                continue;
            }

            executorService.submit(() -> {
                try {
                    executionService.executeMonitorCheck(monitorId);
                } catch (Exception ex) {
                    log.error("Error checking monitor {}: {}", monitorId, ex.getMessage(), ex);
                } finally {
                    inFlightMonitorIds.remove(monitorId);
                }
            });
        }
    }

    @PreDestroy
    public void shutdown() {
        executorService.shutdown();
    }
}
