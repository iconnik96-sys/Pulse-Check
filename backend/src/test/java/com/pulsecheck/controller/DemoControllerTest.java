package com.pulsecheck.controller;

import com.pulsecheck.entity.Incident;
import com.pulsecheck.entity.Monitor;
import com.pulsecheck.entity.MonitorStatus;
import com.pulsecheck.entity.MonitoringResult;
import com.pulsecheck.entity.User;
import com.pulsecheck.repository.IncidentRepository;
import com.pulsecheck.repository.MonitorRepository;
import com.pulsecheck.repository.MonitoringResultRepository;
import com.pulsecheck.repository.NotificationSettingsRepository;
import com.pulsecheck.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "pulsecheck.demo.user-email=demo@pulsecheck.dev")
class DemoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private IncidentRepository incidentRepository;

    @Autowired
    private MonitoringResultRepository resultRepository;

    @Autowired
    private MonitorRepository monitorRepository;

    @Autowired
    private NotificationSettingsRepository settingsRepository;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        incidentRepository.deleteAll();
        resultRepository.deleteAll();
        monitorRepository.deleteAll();
        settingsRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void returnsUnconfiguredWhenDemoUserDoesNotExist() throws Exception {
        mockMvc.perform(get("/api/demo/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.configured").value(false))
                .andExpect(jsonPath("$.monitors.length()").value(0));
    }

    @Test
    void servesDemoUsersMonitorsReadOnlyAndProtectsOtherUsers() throws Exception {
        User demoUser = userRepository.save(new User(UUID.randomUUID(), "Demo Showcase", "demo@pulsecheck.dev"));
        Monitor demoMonitor = new Monitor(demoUser, "GitHub API", "https://api.github.com", 60);
        demoMonitor.setCurrentStatus(MonitorStatus.UP);
        demoMonitor.setLastResponseTimeMs(110);
        demoMonitor.setLastCheckedAt(Instant.now());
        demoMonitor = monitorRepository.save(demoMonitor);

        resultRepository.save(new MonitoringResult(demoMonitor, Instant.now(), MonitorStatus.UP, 110, 200, null));
        incidentRepository.save(new Incident(demoMonitor, Instant.now().minusSeconds(120), "HTTP 503"));

        User privateUser = userRepository.save(new User(UUID.randomUUID(), "Private User", "private@example.com"));
        Monitor privateMonitor = monitorRepository.save(
                new Monitor(privateUser, "Secret Internal", "https://93.184.216.34", 300)
        );

        // Public GET /api/demo/dashboard works without auth
        mockMvc.perform(get("/api/demo/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.configured").value(true))
                .andExpect(jsonPath("$.summary.totalMonitors").value(1))
                .andExpect(jsonPath("$.summary.upCount").value(1))
                .andExpect(jsonPath("$.monitors[0].name").value("GitHub API"))
                .andExpect(jsonPath("$.recentIncidents.length()").value(1));

        // Public GET /api/demo/monitors/{id} + analytics work for demo monitor
        mockMvc.perform(get("/api/demo/monitors/" + demoMonitor.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("GitHub API"));

        mockMvc.perform(get("/api/demo/monitors/" + demoMonitor.getId() + "/uptime"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.uptime24h").value(100.0));

        mockMvc.perform(get("/api/demo/monitors/" + demoMonitor.getId() + "/response-times?range=24h"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/demo/monitors/" + demoMonitor.getId() + "/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        // Private user's monitor is NOT accessible through /api/demo/**
        mockMvc.perform(get("/api/demo/monitors/" + privateMonitor.getId()))
                .andExpect(status().isNotFound());

        // Write endpoints remain strictly protected
        mockMvc.perform(post("/api/monitors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test\",\"url\":\"https://93.184.216.34\",\"intervalSeconds\":300}"))
                .andExpect(status().isUnauthorized());
    }
}
