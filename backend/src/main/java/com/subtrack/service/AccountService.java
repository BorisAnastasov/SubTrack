package com.subtrack.service;

public interface AccountService {
    String updatePreferredCurrency(Long userId, String currency);
    String updateNightThemeEnabled(Long userId, boolean isEnabled);

}
