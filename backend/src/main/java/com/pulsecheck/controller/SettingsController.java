package com.pulsecheck.controller;

import com.pulsecheck.dto.settings.SettingsResponse;
import com.pulsecheck.dto.settings.UpdateSettingsRequest;
import com.pulsecheck.service.SettingsService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/settings")
public class SettingsController {

    private final SettingsService settingsService;

    public SettingsController(SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping
    public ResponseEntity<SettingsResponse> getSettings(Authentication authentication) {
        return ResponseEntity.ok(settingsService.getSettings(authentication));
    }

    @PutMapping
    public ResponseEntity<SettingsResponse> updateSettings(
            @Valid @RequestBody UpdateSettingsRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(settingsService.updateSettings(authentication, request));
    }
}
