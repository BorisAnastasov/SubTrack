package com.subtrack.controller;

import com.subtrack.constant.ApiConstants;
import com.subtrack.dto.request.UpdatePreferredCurrencyRequest;
import com.subtrack.dto.request.UpdateNightThemeRequest;
import com.subtrack.dto.request.UpdateSettingsRequest;
import com.subtrack.dto.response.SettingsResponse;
import com.subtrack.security.CustomUserDetails;
import com.subtrack.service.SettingsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@PreAuthorize("hasAnyAuthority('USER', 'ADMIN')")
public class SettingsController {

    private final SettingsService settingsService;

    @GetMapping(ApiConstants.SETTINGS)
    public ResponseEntity<SettingsResponse> getSettings(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(settingsService.getSettings(userDetails.getId()));
    }

    @PutMapping(ApiConstants.SETTINGS)
    public ResponseEntity<SettingsResponse> updateSettings(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UpdateSettingsRequest request) {
        return ResponseEntity.ok(settingsService.updateSettings(userDetails.getId(), request));
    }

    @PutMapping(ApiConstants.SETTINGS_PREFERRED_CURRENCY)
    public ResponseEntity<String> updatePreferredCurrency(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UpdatePreferredCurrencyRequest request) {
        return ResponseEntity.ok(settingsService.updatePreferredCurrency(userDetails.getId(), request.currency()));
    }

    @PutMapping(ApiConstants.SETTINGS_PREFERRED_THEME)
    public ResponseEntity<String> updatePreferredColorMode(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UpdateNightThemeRequest request) {
        return ResponseEntity.ok(settingsService.updateTheme(
                userDetails.getId(), request.nightThemeEnabled()));
    }

}
