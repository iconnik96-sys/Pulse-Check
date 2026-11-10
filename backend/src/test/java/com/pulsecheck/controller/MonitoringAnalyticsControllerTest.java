package com.pulsecheck.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pulsecheck.dto.monitor.MonitorRequest;
import com.pulsecheck.entity.Monitor;
import com.pulsecheck.entity.MonitorStatus;
import com.pulsecheck.entity.MonitoringResult;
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
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MonitoringAnalyticsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private IncidentRepository incidentRepository;

    @Autowired
    private MonitoringResultRepository resultRepository;

    @Autowired
    private MonitorRepository monitorRepository;

    @Autowired
    private NotificationSettingsRepository notificationSettingsRepository;

    @Autowired
    private UserRepository userRepository;

    private JwtRequestPostProcessor userA;
    private JwtRequestPostProcessor userB;

    @BeforeEach
    void setUp() {
        incidentRepository.deleteAll();
        resultRepository.deleteAll();
        monitorRepository.deleteAll();
        notificationSettingsRepository.deleteAll();
        userRepository.deleteAll();

        userA = supabaseJwt(UUID.randomUUID(), "a@example.com", "User A");
        userB = supabaseJwt(UUID.randomUUID(), "b@example.com", "User B");
    }

    @Test
    void returnsNullUptimeWhenNoChecksExist() throws Exception {
        Long monitorId = createMonitor(userA, "Empty Monitor", "https://93.184.216.34");

        mockMvc.perform(get("/api/monitors/" + monitorId + "/uptime").with(userA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.uptime24h").doesNotExist())
                .andExpect(jsonPath("$.totalChecks24h").value(0));

        mockMvc.perform(get("/api/dashboard/summary").with(userA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalMonitors").value(1))
                .andExpect(jsonPath("$.overallUptime24h").doesNotExist());
    }

    @Test
    void calculatesUptimePaginationAndDashboardSummaryFromRealResults() throws Exception {
        Long monitorId = createMonitor(userA, "Main API", "https://93.184.216.34");
        Monitor monitor = monitorRepository.findById(monitorId).orElseThrow();
        monitor.setCurrentStatus(MonitorStatus.UP);
        monitorRepository.save(monitor);

        Instant now = Instant.now();
        resultRepository.save(new MonitoringResult(monitor, now.minus(1, ChronoUnit.HOURS), MonitorStatus.UP, 120, 200, null));
        resultRepository.save(new MonitoringResult(monitor, now.minus(2, ChronoUnit.HOURS), MonitorStatus.SLOW, 2500, 200, null));
        resultRepository.save(new MonitoringResult(monitor, now.minus(3, ChronoUnit.HOURS), MonitorStatus.DOWN, 500, 500, "HTTP 500"));
        resultRepository.save(new MonitoringResult(monitor, now.minus(3, ChronoUnit.DAYS), MonitorStatus.UP, 100, 200, null));

        mockMvc.perform(get("/api/monitors/" + monitorId + "/uptime").with(userA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.uptime24h").value(66.67))
                .andExpect(jsonPath("$.uptime7d").value(75.0))
                .andExpect(jsonPath("$.totalChecks24h").value(3))
                .andExpect(jsonPath("$.totalChecks7d").value(4));

        mockMvc.perform(get("/api/monitors/" + monitorId + "/history?page=0&size=2&range=24h").with(userA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));

        mockMvc.perform(get("/api/monitors/" + monitorId + "/response-times?range=24h").with(userA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));

        mockMvc.perform(get("/api/dashboard/summary").with(userA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalMonitors").value(1))
                .andExpect(jsonPath("$.upCount").value(1))
                .andExpect(jsonPath("$.overallUptime24h").value(66.67));

        mockMvc.perform(get("/api/monitors/" + monitorId + "/uptime").with(userB))
                .andExpect(status().isNotFound());
    }

    private JwtRequestPostProcessor supabaseJwt(UUID id, String email, String name) {
        return jwt().jwt(j -> j
                .subject(id.toString())
                .claim("email", email)
                .claim("user_metadata", Map.of("name", name))
                .claim("aud", List.of("authenticated")));
    }

    private Long createMonitor(JwtRequestPostProcessor userJwt, String name, String url) throws Exception {
        MonitorRequest req = new MonitorRequest(name, url, 300);
        MvcResult res = mockMvc.perform(post("/api/monitors")
                        .with(userJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }
}
