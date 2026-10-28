package com.pulsecheck.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pulsecheck.dto.monitor.MonitorRequest;
import com.pulsecheck.entity.Monitor;
import com.pulsecheck.entity.MonitorStatus;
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

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MonitorControllerTest {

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

        userA = supabaseJwt(UUID.randomUUID(), "usera@example.com", "User A");
        userB = supabaseJwt(UUID.randomUUID(), "userb@example.com", "User B");
    }

    @Test
    void createListGetAndUpdateMonitor() throws Exception {
        MonitorRequest createReq = new MonitorRequest("Public API", "https://93.184.216.34/api", 60);

        MvcResult createResult = mockMvc.perform(post("/api/monitors")
                        .with(userA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Public API"))
                .andExpect(jsonPath("$.url").value("https://93.184.216.34/api"))
                .andExpect(jsonPath("$.intervalSeconds").value(60))
                .andExpect(jsonPath("$.currentStatus").value("PENDING"))
                .andReturn();

        Long monitorId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .get("id").asLong();

        mockMvc.perform(get("/api/monitors").with(userA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(monitorId));

        mockMvc.perform(get("/api/monitors/" + monitorId).with(userA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Public API"));

        MonitorRequest updateReq = new MonitorRequest("Updated API", "https://93.184.216.34/v2", 300);
        mockMvc.perform(put("/api/monitors/" + monitorId)
                        .with(userA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated API"))
                .andExpect(jsonPath("$.url").value("https://93.184.216.34/v2"))
                .andExpect(jsonPath("$.intervalSeconds").value(300));
    }

    @Test
    void pauseResumeAndSoftDeleteMonitor() throws Exception {
        Long monitorId = createMonitorForUser(userA, "Service One", "https://93.184.216.34");

        mockMvc.perform(post("/api/monitors/" + monitorId + "/pause").with(userA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStatus").value("PAUSED"));

        mockMvc.perform(post("/api/monitors/" + monitorId + "/resume").with(userA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStatus").value("PENDING"));

        mockMvc.perform(delete("/api/monitors/" + monitorId).with(userA))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/monitors").with(userA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        Monitor deleted = monitorRepository.findById(monitorId).orElseThrow();
        assertThat(deleted.getDeletedAt()).isNotNull();
        assertThat(deleted.getCurrentStatus()).isEqualTo(MonitorStatus.PAUSED);
    }

    @Test
    void userCannotAccessOrModifyAnotherUsersMonitor() throws Exception {
        Long userAMonitorId = createMonitorForUser(userA, "User A Site", "https://93.184.216.34");

        mockMvc.perform(get("/api/monitors/" + userAMonitorId).with(userB))
                .andExpect(status().isNotFound());

        MonitorRequest updateReq = new MonitorRequest("Hijack", "https://93.184.216.34", 300);
        mockMvc.perform(put("/api/monitors/" + userAMonitorId)
                        .with(userB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/monitors/" + userAMonitorId).with(userB))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/monitors/" + userAMonitorId + "/pause").with(userB))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidAndSsrfUrlsAreRejected() throws Exception {
        String[] blockedUrls = {
                "http://localhost:8080/health",
                "http://127.0.0.1:8080",
                "http://169.254.169.254/latest/meta-data/",
                "http://192.168.1.10",
                "http://10.0.0.1",
                "ftp://93.184.216.34/file"
        };

        for (String blockedUrl : blockedUrls) {
            MonitorRequest req = new MonitorRequest("Blocked", blockedUrl, 300);
            mockMvc.perform(post("/api/monitors")
                            .with(userA)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isBadRequest());
        }

        MonitorRequest badInterval = new MonitorRequest("Bad Interval", "https://93.184.216.34", 15);
        mockMvc.perform(post("/api/monitors")
                        .with(userA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badInterval)))
                .andExpect(status().isBadRequest());
    }

    private JwtRequestPostProcessor supabaseJwt(UUID id, String email, String name) {
        return jwt().jwt(j -> j
                .subject(id.toString())
                .claim("email", email)
                .claim("user_metadata", Map.of("name", name))
                .claim("aud", List.of("authenticated")));
    }

    private Long createMonitorForUser(JwtRequestPostProcessor userJwt, String name, String url) throws Exception {
        MonitorRequest req = new MonitorRequest(name, url, null);
        MvcResult result = mockMvc.perform(post("/api/monitors")
                        .with(userJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
}
