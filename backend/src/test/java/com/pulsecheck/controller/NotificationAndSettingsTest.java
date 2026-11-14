package com.pulsecheck.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pulsecheck.dto.settings.UpdateSettingsRequest;
import com.pulsecheck.entity.Incident;
import com.pulsecheck.entity.Monitor;
import com.pulsecheck.entity.NotificationSettings;
import com.pulsecheck.entity.User;
import com.pulsecheck.repository.IncidentRepository;
import com.pulsecheck.repository.MonitorRepository;
import com.pulsecheck.repository.MonitoringResultRepository;
import com.pulsecheck.repository.NotificationSettingsRepository;
import com.pulsecheck.repository.UserRepository;
import com.pulsecheck.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotificationAndSettingsTest {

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
    private NotificationSettingsRepository settingsRepository;

    @Autowired
    private UserRepository userRepository;

    private JwtRequestPostProcessor userJwt;

    @BeforeEach
    void setUp() {
        incidentRepository.deleteAll();
        resultRepository.deleteAll();
        monitorRepository.deleteAll();
        settingsRepository.deleteAll();
        userRepository.deleteAll();

        userJwt = jwt().jwt(j -> j
                .subject(UUID.randomUUID().toString())
                .claim("email", "settings@example.com")
                .claim("user_metadata", Map.of("name", "Nikhil"))
                .claim("aud", List.of("authenticated")));
    }

    @Test
    void getAndUpdateSettings() throws Exception {
        mockMvc.perform(get("/api/settings").with(userJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Nikhil"))
                .andExpect(jsonPath("$.emailEnabled").value(true))
                .andExpect(jsonPath("$.mailConfigured").value(false));

        UpdateSettingsRequest update = new UpdateSettingsRequest(
                "Nikhil Updated", true, true, false, "alerts@example.com"
        );
        mockMvc.perform(put("/api/settings")
                        .with(userJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Nikhil Updated"))
                .andExpect(jsonPath("$.alertOnRecovery").value(false))
                .andExpect(jsonPath("$.alertEmail").value("alerts@example.com"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void notificationServiceSendsDownAndRecoveryOnceWithoutDuplicates() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        ObjectProvider<JavaMailSender> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(mailSender);

        NotificationSettingsRepository mockSettingsRepo = mock(NotificationSettingsRepository.class);
        IncidentRepository mockIncidentRepo = mock(IncidentRepository.class);

        User owner = new User(UUID.randomUUID(), "Owner", "owner@example.com");
        Monitor monitor = new Monitor(owner, "Web", "https://93.184.216.34", 300);
        Incident incident = new Incident(monitor, Instant.now(), "HTTP 500");

        NotificationSettings settings = new NotificationSettings(owner);
        when(mockSettingsRepo.findByUserId(any())).thenReturn(Optional.of(settings));

        NotificationService service = new NotificationService(
                provider, mockSettingsRepo, mockIncidentRepo, "smtp.example.com", "noreply@pulsecheck.local"
        );
        assertThat(service.isMailConfigured()).isTrue();

        service.sendDownAlert(incident);
        service.sendDownAlert(incident);
        verify(mailSender, times(1)).send(Mockito.any(SimpleMailMessage.class));
        assertThat(incident.isDownNotified()).isTrue();

        incident.setResolvedAt(Instant.now());
        incident.setDurationSeconds(60L);
        service.sendRecoveryAlert(incident);
        service.sendRecoveryAlert(incident);
        verify(mailSender, times(2)).send(Mockito.any(SimpleMailMessage.class));
        assertThat(incident.isRecoveryNotified()).isTrue();
    }
}
