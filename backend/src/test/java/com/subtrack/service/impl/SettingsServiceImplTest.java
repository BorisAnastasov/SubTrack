package com.subtrack.service.impl;

import com.subtrack.dto.request.UpdateSettingsRequest;
import com.subtrack.dto.response.SettingsResponse;
import com.subtrack.entity.User;
import com.subtrack.exception.user.UserNotFoundException;
import com.subtrack.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SettingsServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private SettingsServiceImpl settingsService;

    @Test
    void testGetSettingsSucceeds() {
        User user = new User();
        user.setPreferredCurrency("CAD");
        user.setNightThemeEnabled(true);
        user.setEmailReminderEnabled(true);
        user.setReminderDaysBefore(5);
        when(userRepository.findById(42L)).thenReturn(Optional.of(user));

        SettingsResponse settings = settingsService.getSettings(42L);

        assertEquals(new SettingsResponse("CAD", true, true, 5),
                settings,
                "Get settings should return the same SettingsResponse.");
    }

    @Test
    void testGetSettingsUserNotFoundThrows() {
        when(userRepository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> settingsService.getSettings(42L),
                "Get settings with non existing user should throw UserNotFoundException.");
    }

    @Test
    void testUpdatesSettingsSucceeds() {
        User user = new User();
        when(userRepository.findById(42L)).thenReturn(Optional.of(user));
        UpdateSettingsRequest request = new UpdateSettingsRequest(" usd ", true, true, 7);

        SettingsResponse settings = settingsService.updateSettings(42L, request);

        assertEquals(new SettingsResponse("USD", true, true, 7), settings);
        assertEquals("USD", user.getPreferredCurrency());
        assertTrue(user.isNightThemeEnabled());
        assertTrue(user.isEmailReminderEnabled());
        assertEquals(7, user.getReminderDaysBefore());
        verify(userRepository).save(user);
    }

    @Test
    void testUpdatesSettingsUserNotFoundThrows() {
        User user = new User();
        when(userRepository.findById(42L)).thenReturn(Optional.empty());
        UpdateSettingsRequest request = mock();

        assertThrows(UserNotFoundException.class, () -> settingsService.updateSettings(42L, request),
                "Update settings for non existing user should throw UserNotFoundException.");
    }

    @Test
    void testUpdatePreferredCurrencySucceeds() {
        User user = new User();
        when(userRepository.findById(42L)).thenReturn(Optional.of(user));

        String currency = settingsService.updatePreferredCurrency(42L, "GBP");

        assertEquals("GBP", currency);
        assertEquals("GBP", user.getPreferredCurrency());
        verify(userRepository).save(user);
    }

    @Test
    void testUpdatePreferredCurrencyWithNormalizationSucceeds() {
        User user = new User();
        when(userRepository.findById(42L)).thenReturn(Optional.of(user));

        String currency = settingsService.updatePreferredCurrency(42L, " gbp ");

        assertEquals("GBP", currency);
        assertEquals("GBP", user.getPreferredCurrency());
        verify(userRepository).save(user);
    }

    @Test
    void testUpdatePreferredCurrencyUserNotFoundThrows() {
        when(userRepository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> settingsService.updatePreferredCurrency(42L, "GBP"),
                "Updating currency for non existing user should throw UserNotFoundException.");
    }

    @Test
    void testUpdateThemeSucceeds() {
        User user = new User();
        when(userRepository.findById(42L)).thenReturn(Optional.of(user));

        String theme = settingsService.updateTheme(42L, true);

        assertEquals("Light theme", theme);
        assertTrue(user.isNightThemeEnabled());
        verify(userRepository).save(user);
    }

    @Test
    void testUpdateThemeWithNightThemeDisabledSucceeds() {
        User user = new User();
        user.setNightThemeEnabled(true);
        when(userRepository.findById(42L)).thenReturn(Optional.of(user));

        String theme = settingsService.updateTheme(42L, false);

        assertEquals("Night theme", theme);
        assertFalse(user.isNightThemeEnabled());
        verify(userRepository).save(user);
    }

    @Test
    void testUpdateThemeUserNotFoundThrows() {
        when(userRepository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> settingsService.updateTheme(42L, true),
                "Updating theme for non existing user should throw UserNotFoundException.");
    }
}
