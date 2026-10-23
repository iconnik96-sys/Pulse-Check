package com.pulsecheck.service;

import com.pulsecheck.dto.auth.UserSummaryResponse;
import com.pulsecheck.entity.NotificationSettings;
import com.pulsecheck.entity.User;
import com.pulsecheck.exception.BadRequestException;
import com.pulsecheck.repository.NotificationSettingsRepository;
import com.pulsecheck.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final NotificationSettingsRepository notificationSettingsRepository;

    public AuthService(
            UserRepository userRepository,
            NotificationSettingsRepository notificationSettingsRepository
    ) {
        this.userRepository = userRepository;
        this.notificationSettingsRepository = notificationSettingsRepository;
    }

    /**
     * Resolves the verified Supabase JWT principal (sub UUID) to our local User row,
     * auto-provisioning the local profile and default notification settings on first login.
     */
    @Transactional
    public User resolveUser(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            throw new BadRequestException("Valid Supabase authentication token is required.");
        }

        UUID supabaseUserId = parseUuid(jwt.getSubject());
        return userRepository.findBySupabaseUserId(supabaseUserId)
                .orElseGet(() -> provisionUser(supabaseUserId, jwt));
    }

    @Transactional
    public UserSummaryResponse getCurrentUser(Authentication authentication) {
        User user = resolveUser(authentication);
        return toUserSummary(user);
    }

    private User provisionUser(UUID supabaseUserId, Jwt jwt) {
        String rawEmail = jwt.getClaimAsString("email");
        String email = (rawEmail != null && !rawEmail.isBlank())
                ? rawEmail.trim().toLowerCase()
                : supabaseUserId + "@users.supabase.local";

        // Link existing row by email if it predates Supabase Auth migration
        User existingByEmail = userRepository.findByEmailIgnoreCase(email).orElse(null);
        if (existingByEmail != null && existingByEmail.getSupabaseUserId() == null) {
            existingByEmail.setSupabaseUserId(supabaseUserId);
            return userRepository.save(existingByEmail);
        }

        String name = extractName(jwt, email);
        User user = new User(supabaseUserId, name, email);
        User savedUser = userRepository.save(user);

        NotificationSettings settings = new NotificationSettings(savedUser);
        notificationSettingsRepository.save(settings);
        return savedUser;
    }

    private String extractName(Jwt jwt, String email) {
        Object metadata = jwt.getClaims().get("user_metadata");
        if (metadata instanceof Map<?, ?> map) {
            Object fullName = map.get("name");
            if (fullName instanceof String s && !s.isBlank()) {
                return s.trim().substring(0, Math.min(s.trim().length(), 100));
            }
        }
        int atIndex = email.indexOf('@');
        String fallback = atIndex > 0 ? email.substring(0, atIndex) : "PulseCheck User";
        return fallback.substring(0, Math.min(fallback.length(), 100));
    }

    private UUID parseUuid(String subject) {
        try {
            return UUID.fromString(subject);
        } catch (Exception ex) {
            throw new BadRequestException("Invalid user identifier in token.");
        }
    }

    public static UserSummaryResponse toUserSummary(User user) {
        return new UserSummaryResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getCreatedAt()
        );
    }
}
