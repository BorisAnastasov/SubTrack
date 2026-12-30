package com.subtrack.config.seeder;

import com.subtrack.constant.RoleConstants;
import com.subtrack.entity.Role;
import com.subtrack.entity.User;
import com.subtrack.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class UserSeeder {

    public static final int REMINDER_DAYS_BEFORE = 7;
    public static final int REMINDER_DAYS_BEFORE_USER = 3;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public List<User> seed(Map<String, Role> roles) {
        User demoUser = seedUser(
                "demo@subtrack.com", "password123", false, Set.of(roles.get(RoleConstants.ROLE_USER)),
                true, false, REMINDER_DAYS_BEFORE_USER);
        User adminUser = seedUser("admin@subtrack.com", "admin123", true,
                Set.of(roles.get(RoleConstants.ROLE_USER), roles.get(RoleConstants.ROLE_ADMIN)),
                false, true, REMINDER_DAYS_BEFORE);
        return List.of(demoUser, adminUser);
    }

    private User seedUser(
            String email,
            String rawPassword,
            boolean premium,
            Set<Role> roles,
            boolean emailRemindersEnabled,
            boolean nightThemeEnabled,
            int reminderDaysBefore) {
        return userRepository.findByEmail(email)
                .map(user -> {
                    if (user.getPreferredCurrency() == null || user.getPreferredCurrency().isBlank()
                            || "BGN".equalsIgnoreCase(user.getPreferredCurrency())) {
                        user.setPreferredCurrency("EUR");
                    }
                    user.setVerified(true);
                    user.setPremium(premium);
                    user.getRoles().addAll(roles);
                    return userRepository.save(user);
                })
                .orElseGet(() -> {
                    User user = new User();
                    user.setEmail(email);
                    user.setPasswordHash(passwordEncoder.encode(rawPassword));
                    user.setPremium(premium);
                    user.setVerified(true);
                    user.setPreferredCurrency("EUR");
                    user.setEmailReminderEnabled(emailRemindersEnabled);
                    user.setNightThemeEnabled(nightThemeEnabled);
                    user.setReminderDaysBefore(reminderDaysBefore);
                    user.setRoles(new HashSet<>(roles));
                    log.info("Seeding user: {}", email);
                    return userRepository.save(user);
                });
    }
}
