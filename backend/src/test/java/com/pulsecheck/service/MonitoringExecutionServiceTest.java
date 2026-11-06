package com.pulsecheck.service;

import com.pulsecheck.entity.Monitor;
import com.pulsecheck.entity.MonitorStatus;
import com.pulsecheck.entity.MonitoringResult;
import com.pulsecheck.entity.User;
import com.pulsecheck.monitoring.CheckOutcome;
import com.pulsecheck.monitoring.WebsiteChecker;
import com.pulsecheck.repository.IncidentRepository;
import com.pulsecheck.repository.MonitorRepository;
import com.pulsecheck.repository.MonitoringResultRepository;
import com.pulsecheck.repository.NotificationSettingsRepository;
import com.pulsecheck.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
class MonitoringExecutionServiceTest {

    @Autowired
    private MonitoringExecutionService executionService;

    @Autowired
    private IncidentRepository incidentRepository;

    @Autowired
    private MonitorRepository monitorRepository;

    @Autowired
    private MonitoringResultRepository resultRepository;

    @Autowired
    private NotificationSettingsRepository notificationSettingsRepository;

    @Autowired
    private UserRepository userRepository;

    @MockitoBean
    private WebsiteChecker websiteChecker;

    private User owner;

    @BeforeEach
    void setUp() {
        incidentRepository.deleteAll();
        resultRepository.deleteAll();
        monitorRepository.deleteAll();
        notificationSettingsRepository.deleteAll();
        userRepository.deleteAll();

        owner = userRepository.save(new User("Test User", "sched@example.com", "hashed"));
    }

    @Test
    void executesActiveMonitorAndPersistsResult() {
        Monitor monitor = monitorRepository.save(
                new Monitor(owner, "API", "https://93.184.216.34/health", 60)
        );

        when(websiteChecker.check("https://93.184.216.34/health"))
                .thenReturn(new CheckOutcome(MonitorStatus.UP, 145, 200, null));

        executionService.executeMonitorCheck(monitor.getId());

        Monitor updated = monitorRepository.findById(monitor.getId()).orElseThrow();
        assertThat(updated.getCurrentStatus()).isEqualTo(MonitorStatus.UP);
        assertThat(updated.getLastResponseTimeMs()).isEqualTo(145);
        assertThat(updated.getLastCheckedAt()).isNotNull();
        assertThat(updated.getNextCheckAt()).isAfter(updated.getLastCheckedAt());

        List<MonitoringResult> results = resultRepository
                .findByMonitorIdOrderByCheckedAtDesc(monitor.getId(), PageRequest.of(0, 10))
                .getContent();
        assertThat(results).hasSize(1);
        assertThat(results.get(0).getStatus()).isEqualTo(MonitorStatus.UP);
        assertThat(results.get(0).getHttpStatusCode()).isEqualTo(200);
    }

    @Test
    void skipsPausedAndDeletedMonitors() {
        Monitor paused = new Monitor(owner, "Paused", "https://93.184.216.34/p", 300);
        paused.setCurrentStatus(MonitorStatus.PAUSED);
        paused = monitorRepository.save(paused);

        Monitor deleted = new Monitor(owner, "Deleted", "https://93.184.216.34/d", 300);
        deleted.setDeletedAt(Instant.now());
        deleted = monitorRepository.save(deleted);

        executionService.executeMonitorCheck(paused.getId());
        executionService.executeMonitorCheck(deleted.getId());

        verifyNoInteractions(websiteChecker);
        assertThat(resultRepository.count()).isZero();
    }
}
