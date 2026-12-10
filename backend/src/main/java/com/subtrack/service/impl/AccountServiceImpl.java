package com.subtrack.service.impl;

import com.subtrack.constant.MessageConstants;
import com.subtrack.entity.User;
import com.subtrack.repository.UserRepository;
import com.subtrack.service.AccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {

    private final UserRepository userRepository;

    @Override
    @Transactional
    public String updatePreferredCurrency(Long userId, String currency) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException(MessageConstants.ERROR_USER_NOT_FOUND));
        String normalizedCurrency = currency.trim().toUpperCase(java.util.Locale.ROOT);
        user.setPreferredCurrency(normalizedCurrency);
        userRepository.save(user);
        return normalizedCurrency;
    }

    @Override
    @Transactional
    public String updateNightThemeEnabled(Long userId, boolean isEnabled) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException(MessageConstants.ERROR_USER_NOT_FOUND));
        user.setNightThemeEnabled(isEnabled);
        userRepository.save(user);
        return user.isNightThemeEnabled() ? "Light theme" : "Night theme";
    }
}
