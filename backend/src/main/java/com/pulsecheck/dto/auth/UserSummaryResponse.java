package com.pulsecheck.dto.auth;

import java.time.Instant;

public record UserSummaryResponse(
        Long id,
        String name,
        String email,
        Instant createdAt
) {
}
