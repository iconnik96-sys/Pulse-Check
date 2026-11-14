package com.pulsecheck.repository;

import com.pulsecheck.entity.Incident;
import com.pulsecheck.entity.IncidentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IncidentRepository extends JpaRepository<Incident, Long> {

    Optional<Incident> findFirstByMonitorIdAndStatusOrderByStartedAtDesc(
            Long monitorId,
            IncidentStatus status
    );

    Page<Incident> findByMonitorUserIdOrderByStartedAtDesc(Long userId, Pageable pageable);

    Page<Incident> findByMonitorUserIdAndStatusOrderByStartedAtDesc(
            Long userId,
            IncidentStatus status,
            Pageable pageable
    );

    Optional<Incident> findByIdAndMonitorUserId(Long id, Long userId);
}
