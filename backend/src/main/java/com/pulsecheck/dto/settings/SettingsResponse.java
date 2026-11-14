package com.pulsecheck.dto.settings;

public record SettingsResponse(
        String name,
        String email,
        boolean emailEnabled,
        boolean alertOnDown,
        boolean alertOnRecovery,
        String alertEmail,
        boolean mailConfigured
) {
}
