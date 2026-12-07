package com.pulsecheck.service;

import com.pulsecheck.dto.common.PagedResponse;
import com.pulsecheck.dto.demo.DemoDashboardResponse;
import com.pulsecheck.dto.incident.IncidentResponse;
import com.pulsecheck.dto.monitor.MonitorResponse;
import com.pulsecheck.dto.monitoring.DashboardSummaryResponse;
import com.pulsecheck.dto.monitoring.MonitoringResultResponse;
import com.pulsecheck.dto.monitoring.ResponseTimePoint;
import com.pulsecheck.dto.monitoring.UptimeSummaryResponse;
import com.pulsecheck.entity.Incident;
import com.pulsecheck.entity.Monitor;
import com.pulsecheck.entity.MonitorStatus;
import com.pulsecheck.entity.MonitoringResult;
import com.pulsecheck.entity.User;
import com.pulsecheck.exception.ResourceNotFoundException;
import com.pulsecheck.repository.IncidentRepository;
import com.pulsecheck.repository.MonitorRepository;
import com.pulsecheck.repository.MonitoringResultRepository;
import com.pulsecheck.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Provides read-only access to a single designated showcase account's real
 * monitoring data so recruiters can inspect PulseCheck without logging in.
 */
@Service
public class DemoService {

    private static final Set<MonitorStatus> SUCCESS_STATUSES = Set.of(MonitorStatus.UP, MonitorStatus.SLOW);

    private final String demoUserEmail;
    private final UserRepository userRepository;
    private final MonitorRepository monitorRepository;
    private final MonitoringResultRepository resultRepository;
    private final IncidentRepository incidentRepository;

    public DemoService(
            @Value("${pulsecheck.demo.user-email:}") String demoUserEmail,
            UserRepository userRepository,
            MonitorRepository monitorRepository,
            MonitoringResultRepository resultRepository,
            IncidentRepository incidentRepository
    ) {
        this.demoUserEmail = demoUserEmail != null ? demoUserEmail.trim() : "";
        this.userRepository = userRepository;
        this.monitorRepository = monitorRepository;
        this.resultRepository = resultRepository;
        this.incidentRepository = incidentRepository;
    }

    @Transactional(readOnly = true)
    public DemoDashboardResponse getDemoDashboard() {
        User demoUser = findDemoUserOrNull();
        if (demoUser == null) {
            return new DemoDashboardResponse(false, null, List.of(), List.of());
        }

        List<Monitor> monitors = monitorRepository
                .findAllByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(demoUser.getId());

        long upCount = 0;
        long downCount = 0;
        long slowCount = 0;
        long pausedCount = 0;
        long totalChecks24h = 0;
        long successfulChecks24h = 0;
        Instant since24h = Instant.now().minus(24, ChronoUnit.HOURS);

        List<MonitorResponse> monitorResponses = new ArrayList<>();
        for (Monitor m : monitors) {
            monitorResponses.add(MonitorService.toResponse(m));
            switch (m.getCurrentStatus()) {
                case UP -> upCount++;
                case DOWN -> downCount++;
                case SLOW -> slowCount++;
                case PAUSED -> pausedCount++;
                case PENDING -> {
                }
            }
            long checks = resultRepository.countByMonitorIdAndCheckedAtGreaterThanEqual(m.getId(), since24h);
            if (checks > 0) {
                totalChecks24h += checks;
                successfulChecks24h += resultRepository.countByMonitorIdAndStatusInAndCheckedAtGreaterThanEqual(
                        m.getId(), SUCCESS_STATUSES, since24h
                );
            }
        }

        Double overallUptime24h = totalChecks24h > 0
                ? roundTwoDecimals((successfulChecks24h * 100.0) / totalChecks24h)
                : null;

        DashboardSummaryResponse summary = new DashboardSummaryResponse(
                monitors.size(), upCount, downCount, slowCount, pausedCount, overallUptime24h
        );

        Page<Incident> incidentPage = incidentRepository
                .findByMonitorUserIdOrderByStartedAtDesc(demoUser.getId(), PageRequest.of(0, 10));
        List<IncidentResponse> incidents = new ArrayList<>();
        for (Incident inc : incidentPage.getContent()) {
            incidents.add(toIncidentResponse(inc));
        }

        return new DemoDashboardResponse(true, summary, monitorResponses, incidents);
    }

    @Transactional(readOnly = true)
    public MonitorResponse getDemoMonitor(Long monitorId) {
        return MonitorService.toResponse(getDemoOwnedMonitor(monitorId));
    }

    @Transactional(readOnly = true)
    public UptimeSummaryResponse getDemoUptime(Long monitorId) {
        Monitor monitor = getDemoOwnedMonitor(monitorId);
        Instant now = Instant.now();
        Instant since24h = now.minus(24, ChronoUnit.HOURS);
        Instant since7d = now.minus(7, ChronoUnit.DAYS);
        Instant since30d = now.minus(30, ChronoUnit.DAYS);

        long total24h = resultRepository.countByMonitorIdAndCheckedAtGreaterThanEqual(monitor.getId(), since24h);
        long total7d = resultRepository.countByMonitorIdAndCheckedAtGreaterThanEqual(monitor.getId(), since7d);
        long total30d = resultRepository.countByMonitorIdAndCheckedAtGreaterThanEqual(monitor.getId(), since30d);

        return new UptimeSummaryResponse(
                monitor.getId(),
                calculateUptime(monitor.getId(), since24h, total24h),
                calculateUptime(monitor.getId(), since7d, total7d),
                calculateUptime(monitor.getId(), since30d, total30d),
                total24h,
                total7d,
                total30d
        );
    }

    @Transactional(readOnly = true)
    public List<ResponseTimePoint> getDemoResponseTimes(Long monitorId, String range) {
        Monitor monitor = getDemoOwnedMonitor(monitorId);
        Instant since = "7d".equalsIgnoreCase(range)
                ? Instant.now().minus(7, ChronoUnit.DAYS)
                : Instant.now().minus(24, ChronoUnit.HOURS);

        List<MonitoringResult> results = resultRepository
                .findByMonitorIdAndCheckedAtGreaterThanEqualOrderByCheckedAtAsc(monitor.getId(), since);
        List<ResponseTimePoint> points = new ArrayList<>();
        for (MonitoringResult r : results) {
            points.add(new ResponseTimePoint(r.getCheckedAt(), r.getResponseTimeMs(), r.getStatus()));
        }
        return points;
    }

    @Transactional(readOnly = true)
    public PagedResponse<MonitoringResultResponse> getDemoHistory(Long monitorId, int page, int size, String range) {
        Monitor monitor = getDemoOwnedMonitor(monitorId);
        int boundedSize = Math.min(Math.max(size, 1), 100);
        Pageable pageable = PageRequest.of(Math.max(page, 0), boundedSize);

        Page<MonitoringResult> resultPage;
        if ("24h".equalsIgnoreCase(range)) {
            resultPage = resultRepository.findByMonitorIdAndCheckedAtGreaterThanEqualOrderByCheckedAtDesc(
                    monitor.getId(), Instant.now().minus(24, ChronoUnit.HOURS), pageable);
        } else if ("7d".equalsIgnoreCase(range)) {
            resultPage = resultRepository.findByMonitorIdAndCheckedAtGreaterThanEqualOrderByCheckedAtDesc(
                    monitor.getId(), Instant.now().minus(7, ChronoUnit.DAYS), pageable);
        } else {
            resultPage = resultRepository.findByMonitorIdOrderByCheckedAtDesc(monitor.getId(), pageable);
        }

        List<MonitoringResultResponse> items = new ArrayList<>();
        for (MonitoringResult r : resultPage.getContent()) {
            items.add(new MonitoringResultResponse(
                    r.getId(), r.getCheckedAt(), r.getStatus(), r.getResponseTimeMs(), r.getHttpStatusCode(), r.getErrorMessage()
            ));
        }

        return new PagedResponse<>(
                items, resultPage.getNumber(), resultPage.getSize(), resultPage.getTotalElements(), resultPage.getTotalPages()
        );
    }

    private User findDemoUserOrNull() {
        if (demoUserEmail.isEmpty()) {
            return null;
        }
        return userRepository.findByEmailIgnoreCase(demoUserEmail).orElse(null);
    }

    private Monitor getDemoOwnedMonitor(Long monitorId) {
        User demoUser = findDemoUserOrNull();
        if (demoUser == null) {
            throw new ResourceNotFoundException("Demo monitor not found.");
        }
        return monitorRepository.findByIdAndUserIdAndDeletedAtIsNull(monitorId, demoUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Demo monitor not found."));
    }

    private Double calculateUptime(Long monitorId, Instant since, long totalChecks) {
        if (totalChecks == 0) return null;
        long successful = resultRepository.countByMonitorIdAndStatusInAndCheckedAtGreaterThanEqual(
                monitorId, SUCCESS_STATUSES, since
        );
        return roundTwoDecimals((successful * 100.0) / totalChecks);
    }

    private double roundTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private IncidentResponse toIncidentResponse(Incident incident) {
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
