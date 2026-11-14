package com.pulsecheck.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pulsecheck.dto.monitor.MonitorRequest;
import com.pulsecheck.entity.MonitorStatus;
import com.pulsecheck.monitoring.CheckOutcome;
import com.pulsecheck.repository.IncidentRepository;
import com.pulsecheck.repository.MonitorRepository;
import com.pulsecheck.repository.MonitoringResultRepository;
import com.pulsecheck.repository.NotificationSettingsRepository;
import com.pulsecheck.repository.UserRepository;
import com.pulsecheck.service.MonitoringExecutionService;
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
class IncidentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MonitoringExecutionService executionService;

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

        userA = supabaseJwt(UUID.randomUUID(), "inc-a@example.com", "User A");
        userB = supabaseJwt(UUID.randomUUID(), "inc-b@example.com", "User B");
    }

    @Test
    void opensOnceOnConsecutiveDownsAndResolvesOnRecovery() throws Exception {
        Long monitorId = createMonitor(userA, "Billing API", "https://93.184.216.34");

        executionService.recordCheckOutcome(monitorId, new CheckOutcome(MonitorStatus.DOWN, 120, 503, "HTTP 503"));
        executionService.recordCheckOutcome(monitorId, new CheckOutcome(MonitorStatus.DOWN, 130, 503, "HTTP 503"));

        MvcResult openList = mockMvc.perform(get("/api/incidents?status=OPEN").with(userA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].status").value("OPEN"))
                .andExpect(jsonPath("$.content[0].errorDetails").value("HTTP 503"))
                .andReturn();

        Long incidentId = objectMapper.readTree(openList.getResponse().getContentAsString())
                .get("content").get(0).get("id").asLong();

        executionService.recordCheckOutcome(monitorId, new CheckOutcome(MonitorStatus.UP, 95, 200, null));

        mockMvc.perform(get("/api/incidents/" + incidentId).with(userA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.resolvedAt").isNotEmpty())
                .andExpect(jsonPath("$.durationSeconds").isNumber());

        mockMvc.perform(get("/api/incidents/" + incidentId).with(userB))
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
