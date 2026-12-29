package com.subtrack.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {

    public static final int REMINDER_DAYS_BEFORE = 3;
    private String accessToken;

    @JsonIgnore
    private String refreshToken;

    @Builder.Default
    private String tokenType = "Bearer";

    private Long id;
    private String email;
    private boolean isPremium;
    private String preferredCurrency;
    private boolean nightThemeEnabled;
    private boolean emailReminderEnabled;
    private int reminderDaysBefore;
    private List<String> roles;

    public AuthResponse(String accessToken, String refreshToken, Long id,
                        String email, boolean isPremium, String preferredCurrency,
                        boolean nightThemeEnabled, List<String> roles) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.tokenType = "Bearer";
        this.id = id;
        this.email = email;
        this.isPremium = isPremium;
        this.preferredCurrency = preferredCurrency;
        this.nightThemeEnabled = nightThemeEnabled;
        this.emailReminderEnabled = false;
        this.reminderDaysBefore = REMINDER_DAYS_BEFORE;
        this.roles = roles;
    }

    public AuthResponse(String accessToken, String refreshToken, Long id,
                                    String email, boolean isPremium, String preferredCurrency,
                                    boolean nightThemeEnabled, boolean emailReminderEnabled,
                                    int reminderDaysBefore, List<String> roles) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.tokenType = "Bearer";
        this.id = id;
        this.email = email;
        this.isPremium = isPremium;
        this.preferredCurrency = preferredCurrency;
        this.nightThemeEnabled = nightThemeEnabled;
        this.emailReminderEnabled = emailReminderEnabled;
        this.reminderDaysBefore = reminderDaysBefore;
        this.roles = roles;
    }
}