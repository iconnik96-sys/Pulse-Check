package com.pulsecheck.dto.settings;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateSettingsRequest(
        @NotBlank(message = "Name is required")
        @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
        String name,

        boolean emailEnabled,
        boolean alertOnDown,
        boolean alertOnRecovery,

        @Email(message = "Alert email must be a valid email address")
        @Size(max = 255, message = "Alert email must be at most 255 characters")
        String alertEmail
) {
}
