package com.subtrack.service.impl;

import com.subtrack.constant.MessageConstants;
import com.subtrack.dto.request.UpdateSettingsRequest;
import com.subtrack.dto.response.SettingsResponse;
import com.subtrack.entity.User;
import com.subtrack.exception.user.UserNotFoundException;
import com.subtrack.repository.UserRepository;
import com.subtrack.service.SettingsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SettingsServiceImpl implements SettingsService {

    private final UserRepository userRepository;

    @Override
    public SettingsResponse getSettings(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(MessageConstants.ERROR_USER_NOT_FOUND + userId));
        return toSettingsResponse(user);
    }

    @Override
    @Transactional
    public SettingsResponse updateSettings(Long userId, UpdateSettingsRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(MessageConstants.ERROR_USER_NOT_FOUND + userId));
        user.setPreferredCurrency(request.currency().trim().toUpperCase(java.util.Locale.ROOT));
        user.setNightThemeEnabled(request.nightThemeEnabled());
        user.setEmailReminderEnabled(request.emailReminderEnabled());
        user.setReminderDaysBefore(request.reminderDaysBefore());
        userRepository.save(user);
        return toSettingsResponse(user);
    }

    private SettingsResponse toSettingsResponse(User user) {
        return new SettingsResponse(
                user.getPreferredCurrency(),
                user.isNightThemeEnabled(),
                user.isEmailReminderEnabled(),
                user.getReminderDaysBefore());
    }

    @Override
    @Transactional
    public String updatePreferredCurrency(Long userId, String currency) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(MessageConstants.ERROR_USER_NOT_FOUND + userId));
        String normalizedCurrency = currency.trim().toUpperCase(java.util.Locale.ROOT);
        user.setPreferredCurrency(normalizedCurrency);
        userRepository.save(user);
        return normalizedCurrency;
    }

    @Override
    @Transactional
    public String updateTheme(Long userId, boolean isNightEnabled) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(MessageConstants.ERROR_USER_NOT_FOUND + userId));
        user.setNightThemeEnabled(isNightEnabled);
        userRepository.save(user);
        return user.isNightThemeEnabled() ? "Light theme" : "Night theme";
    }
}
