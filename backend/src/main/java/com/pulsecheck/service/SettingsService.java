package com.pulsecheck.service;

import com.pulsecheck.dto.settings.SettingsResponse;
import com.pulsecheck.dto.settings.UpdateSettingsRequest;
import com.pulsecheck.entity.NotificationSettings;
import com.pulsecheck.entity.User;
import com.pulsecheck.repository.NotificationSettingsRepository;
import com.pulsecheck.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SettingsService {

    private final AuthService authService;
    private final UserRepository userRepository;
    private final NotificationSettingsRepository settingsRepository;
    private final NotificationService notificationService;

    public SettingsService(
            AuthService authService,
            UserRepository userRepository,
            NotificationSettingsRepository settingsRepository,
            NotificationService notificationService
    ) {
        this.authService = authService;
        this.userRepository = userRepository;
        this.settingsRepository = settingsRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public SettingsResponse getSettings(Authentication authentication) {
        User user = authService.resolveUser(authentication);
        NotificationSettings settings = settingsRepository.findByUserId(user.getId())
                .orElseGet(() -> new NotificationSettings(user));

        return toResponse(user, settings);
    }

    @Transactional
    public SettingsResponse updateSettings(Authentication authentication, UpdateSettingsRequest request) {
        User user = authService.resolveUser(authentication);
        user.setName(request.name().trim());
        userRepository.save(user);

        NotificationSettings settings = settingsRepository.findByUserId(user.getId())
                .orElseGet(() -> new NotificationSettings(user));
        settings.setEmailEnabled(request.emailEnabled());
        settings.setAlertOnDown(request.alertOnDown());
        settings.setAlertOnRecovery(request.alertOnRecovery());
        settings.setAlertEmail(
                request.alertEmail() != null && !request.alertEmail().isBlank()
                        ? request.alertEmail().trim()
                        : user.getEmail()
        );

        NotificationSettings saved = settingsRepository.save(settings);
        return toResponse(user, saved);
    }

    private SettingsResponse toResponse(User user, NotificationSettings settings) {
        return new SettingsResponse(
                user.getName(),
                user.getEmail(),
                settings.isEmailEnabled(),
                settings.isAlertOnDown(),
                settings.isAlertOnRecovery(),
                settings.getAlertEmail(),
                notificationService.isMailConfigured()
        );
    }
}
