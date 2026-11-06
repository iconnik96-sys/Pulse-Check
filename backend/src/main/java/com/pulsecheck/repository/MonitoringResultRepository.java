package com.pulsecheck.repository;

import com.pulsecheck.entity.MonitorStatus;
import com.pulsecheck.entity.MonitoringResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface MonitoringResultRepository extends JpaRepository<MonitoringResult, Long> {

    Page<MonitoringResult> findByMonitorIdOrderByCheckedAtDesc(Long monitorId, Pageable pageable);

    Page<MonitoringResult> findByMonitorIdAndCheckedAtGreaterThanEqualOrderByCheckedAtDesc(
            Long monitorId,
            Instant since,
            Pageable pageable
    );

    List<MonitoringResult> findByMonitorIdAndCheckedAtGreaterThanEqualOrderByCheckedAtAsc(
            Long monitorId,
            Instant since
    );

    long countByMonitorIdAndCheckedAtGreaterThanEqual(Long monitorId, Instant since);

    long countByMonitorIdAndStatusInAndCheckedAtGreaterThanEqual(
            Long monitorId,
            Collection<MonitorStatus> statuses,
            Instant since
    );
}
