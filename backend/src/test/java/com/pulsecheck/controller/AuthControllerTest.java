package com.pulsecheck.controller;

import com.pulsecheck.entity.User;
import com.pulsecheck.repository.IncidentRepository;
import com.pulsecheck.repository.MonitorRepository;
import com.pulsecheck.repository.MonitoringResultRepository;
import com.pulsecheck.repository.NotificationSettingsRepository;
import com.pulsecheck.repository.UserRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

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

    @Value("${pulsecheck.supabase.jwt-secret}")
    private String jwtSecret;

    @Value("${pulsecheck.supabase.url}")
    private String supabaseUrl;

    @BeforeEach
    void cleanUp() {
        incidentRepository.deleteAll();
        resultRepository.deleteAll();
        monitorRepository.deleteAll();
        notificationSettingsRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void validSupabaseJwtAutoProvisionsUserAndReturnsMe() throws Exception {
        UUID supabaseId = UUID.randomUUID();
        String token = buildToken(
                supabaseId.toString(),
                supabaseUrl + "/auth/v1",
                List.of("authenticated"),
                Instant.now().plusSeconds(3600),
                "nikhil@example.com",
                "Nikhil"
        );

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("nikhil@example.com"))
                .andExpect(jsonPath("$.name").value("Nikhil"));

        User saved = userRepository.findBySupabaseUserId(supabaseId).orElseThrow();
        assertThat(saved.getPasswordHash()).isNull();
        assertThat(notificationSettingsRepository.findByUserId(saved.getId())).isPresent();
    }

    @Test
    void rejectsExpiredWrongIssuerWrongAudienceAndNonUuidSubject() throws Exception {
        String expired = buildToken(
                UUID.randomUUID().toString(),
                supabaseUrl + "/auth/v1",
                List.of("authenticated"),
                Instant.now().minusSeconds(60),
                "exp@example.com",
                "Exp"
        );
        String wrongIssuer = buildToken(
                UUID.randomUUID().toString(),
                "https://evil.example.com/auth/v1",
                List.of("authenticated"),
                Instant.now().plusSeconds(3600),
                "iss@example.com",
                "Iss"
        );
        String wrongAudience = buildToken(
                UUID.randomUUID().toString(),
                supabaseUrl + "/auth/v1",
                List.of("anon"),
                Instant.now().plusSeconds(3600),
                "aud@example.com",
                "Aud"
        );
        String nonUuidSub = buildToken(
                "not-a-uuid",
                supabaseUrl + "/auth/v1",
                List.of("authenticated"),
                Instant.now().plusSeconds(3600),
                "sub@example.com",
                "Sub"
        );

        for (String badToken : List.of(expired, wrongIssuer, wrongAudience, nonUuidSub)) {
            mockMvc.perform(get("/api/auth/me")
                            .header("Authorization", "Bearer " + badToken))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Test
    void accessingMeWithoutTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    private String buildToken(
            String subject,
            String issuer,
            List<String> audience,
            Instant expiresAt,
            String email,
            String name
    ) {
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .subject(subject)
                .issuer(issuer)
                .audience().add(audience).and()
                .expiration(Date.from(expiresAt))
                .claim("email", email)
                .claim("user_metadata", Map.of("name", name))
                .signWith(key)
                .compact();
    }
}
