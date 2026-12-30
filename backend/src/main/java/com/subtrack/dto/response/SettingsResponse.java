package com.subtrack.dto.response;

public record SettingsResponse(
        String preferredCurrency,
        boolean nightThemeEnabled,
        boolean emailReminderEnabled,
        int reminderDaysBefore
) {
}
