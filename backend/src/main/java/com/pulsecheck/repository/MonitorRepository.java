package com.pulsecheck.repository;

import com.pulsecheck.entity.Monitor;
import com.pulsecheck.entity.MonitorStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface MonitorRepository extends JpaRepository<Monitor, Long> {

    List<Monitor> findAllByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(Long userId);

    Optional<Monitor> findByIdAndUserIdAndDeletedAtIsNull(Long id, Long userId);

    List<Monitor> findAllByDeletedAtIsNullAndCurrentStatusNotAndNextCheckAtLessThanEqual(
            MonitorStatus excludedStatus,
            Instant now
    );
}
