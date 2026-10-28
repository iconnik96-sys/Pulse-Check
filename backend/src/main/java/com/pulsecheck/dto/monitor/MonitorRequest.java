package com.pulsecheck.dto.monitor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MonitorRequest(
        @NotBlank(message = "Monitor name is required")
        @Size(min = 2, max = 120, message = "Name must be between 2 and 120 characters")
        String name,

        @NotBlank(message = "Monitor URL is required")
        @Size(max = 2048, message = "URL must be at most 2048 characters")
        String url,

        Integer intervalSeconds
) {
}
