package com.pulsecheck.service;

import com.pulsecheck.dto.common.PagedResponse;
import com.pulsecheck.dto.monitoring.DashboardSummaryResponse;
import com.pulsecheck.dto.monitoring.MonitoringResultResponse;
import com.pulsecheck.dto.monitoring.ResponseTimePoint;
import com.pulsecheck.dto.monitoring.UptimeSummaryResponse;
import com.pulsecheck.entity.Monitor;
import com.pulsecheck.entity.MonitorStatus;
import com.pulsecheck.entity.MonitoringResult;
import com.pulsecheck.entity.User;
import com.pulsecheck.repository.MonitorRepository;
import com.pulsecheck.repository.MonitoringResultRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class MonitoringAnalyticsService {

    private static final Set<MonitorStatus> SUCCESS_STATUSES = Set.of(MonitorStatus.UP, MonitorStatus.SLOW);

    private final MonitorService monitorService;
    private final AuthService authService;
    private final MonitorRepository monitorRepository;
    private final MonitoringResultRepository resultRepository;

    public MonitoringAnalyticsService(
            MonitorService monitorService,
            AuthService authService,
            MonitorRepository monitorRepository,
            MonitoringResultRepository resultRepository
    ) {
        this.monitorService = monitorService;
        this.authService = authService;
        this.monitorRepository = monitorRepository;
        this.resultRepository = resultRepository;
    }

    @Transactional
    public PagedResponse<MonitoringResultResponse> getHistory(
            Long monitorId,
            Authentication authentication,
            int page,
            int size,
            String range
    ) {
        Monitor monitor = monitorService.getOwnedMonitor(monitorId, authentication);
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
                    r.getId(),
                    r.getCheckedAt(),
                    r.getStatus(),
                    r.getResponseTimeMs(),
                    r.getHttpStatusCode(),
                    r.getErrorMessage()
            ));
        }

        return new PagedResponse<>(
                items,
                resultPage.getNumber(),
                resultPage.getSize(),
                resultPage.getTotalElements(),
                resultPage.getTotalPages()
        );
    }

    @Transactional
    public UptimeSummaryResponse getUptimeSummary(Long monitorId, Authentication authentication) {
        Monitor monitor = monitorService.getOwnedMonitor(monitorId, authentication);
        Instant now = Instant.now();

        Instant since24h = now.minus(24, ChronoUnit.HOURS);
        Instant since7d = now.minus(7, ChronoUnit.DAYS);
        Instant since30d = now.minus(30, ChronoUnit.DAYS);

        long total24h = resultRepository.countByMonitorIdAndCheckedAtGreaterThanEqual(monitor.getId(), since24h);
        long total7d = resultRepository.countByMonitorIdAndCheckedAtGreaterThanEqual(monitor.getId(), since7d);
        long total30d = resultRepository.countByMonitorIdAndCheckedAtGreaterThanEqual(monitor.getId(), since30d);

        Double uptime24h = calculateUptime(monitor.getId(), since24h, total24h);
        Double uptime7d = calculateUptime(monitor.getId(), since7d, total7d);
        Double uptime30d = calculateUptime(monitor.getId(), since30d, total30d);

        return new UptimeSummaryResponse(
                monitor.getId(),
                uptime24h,
                uptime7d,
                uptime30d,
                total24h,
                total7d,
                total30d
        );
    }

    @Transactional
    public List<ResponseTimePoint> getResponseTimes(Long monitorId, Authentication authentication, String range) {
        Monitor monitor = monitorService.getOwnedMonitor(monitorId, authentication);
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

    @Transactional
    public DashboardSummaryResponse getDashboardSummary(Authentication authentication) {
        User owner = authService.resolveUser(authentication);
        List<Monitor> monitors = monitorRepository
                .findAllByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(owner.getId());

        long upCount = 0;
        long downCount = 0;
        long slowCount = 0;
        long pausedCount = 0;

        Instant since24h = Instant.now().minus(24, ChronoUnit.HOURS);
        long totalChecks24h = 0;
        long successfulChecks24h = 0;

        for (Monitor m : monitors) {
            switch (m.getCurrentStatus()) {
                case UP -> upCount++;
                case DOWN -> downCount++;
                case SLOW -> slowCount++;
                case PAUSED -> pausedCount++;
                case PENDING -> {
                }
            }

            long monitorChecks = resultRepository.countByMonitorIdAndCheckedAtGreaterThanEqual(m.getId(), since24h);
            if (monitorChecks > 0) {
                totalChecks24h += monitorChecks;
                successfulChecks24h += resultRepository.countByMonitorIdAndStatusInAndCheckedAtGreaterThanEqual(
                        m.getId(), SUCCESS_STATUSES, since24h
                );
            }
        }

        Double overallUptime24h = totalChecks24h > 0
                ? roundTwoDecimals((successfulChecks24h * 100.0) / totalChecks24h)
                : null;

        return new DashboardSummaryResponse(
                monitors.size(),
                upCount,
                downCount,
                slowCount,
                pausedCount,
                overallUptime24h
        );
    }

    private Double calculateUptime(Long monitorId, Instant since, long totalChecks) {
        if (totalChecks == 0) {
            return null;
        }
        long successful = resultRepository.countByMonitorIdAndStatusInAndCheckedAtGreaterThanEqual(
                monitorId, SUCCESS_STATUSES, since
        );
        return roundTwoDecimals((successful * 100.0) / totalChecks);
    }

    private double roundTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
