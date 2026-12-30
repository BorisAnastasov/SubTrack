package com.subtrack.service;

import com.subtrack.dto.request.UpdateSettingsRequest;
import com.subtrack.dto.response.SettingsResponse;

public interface SettingsService {
    SettingsResponse getSettings(Long userId);

    SettingsResponse updateSettings(Long userId, UpdateSettingsRequest request);

    String updatePreferredCurrency(Long userId, String currency);

    String updateTheme(Long userId, boolean isEnabled);
}
