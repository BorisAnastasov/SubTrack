package com.subtrack.config;

import com.subtrack.constant.RoleConstants;
import com.subtrack.entity.Category;
import com.subtrack.entity.Role;
import com.subtrack.entity.Subscription;
import com.subtrack.entity.SubscriptionReminder;
import com.subtrack.entity.SubscriptionStatusChange;
import com.subtrack.entity.TaxObligation;
import com.subtrack.entity.User;
import com.subtrack.entity.enums.BillingCycle;
import com.subtrack.entity.enums.SubscriptionStatus;
import com.subtrack.repository.CategoryRepository;
import com.subtrack.repository.RoleRepository;
import com.subtrack.repository.SubscriptionReminderRepository;
import com.subtrack.repository.SubscriptionRepository;
import com.subtrack.repository.SubscriptionStatusChangeRepository;
import com.subtrack.repository.TaxObligationRepository;
import com.subtrack.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class DatabaseSeeder implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionReminderRepository reminderRepository;
    private final SubscriptionStatusChangeRepository statusChangeRepository;
    private final TaxObligationRepository taxObligationRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        log.info("Starting database seeding process...");

        Role userRole = seedRole(RoleConstants.ROLE_USER);
        Role adminRole = seedRole(RoleConstants.ROLE_ADMIN);

        User demoUser = seedUser("demo@subtrack.com", "password123", false, "EUR", Set.of(userRole));
        User adminUser = seedUser(
                "admin@subtrack.com", "admin123", true, "EUR", Set.of(userRole, adminRole));

        Category streaming = seedCategory("Streaming", "#E50914", null);
        Category software = seedCategory("Software & Tools", "#007ACC", null);
        Category utilities = seedCategory("Utilities", "#F5A623", null);
        Category entertainment = seedCategory("Entertainment", "#8E44AD", null);
        Category productivity = seedCategory("Productivity", "#2E86C1", null);
        seedCategory("Taxes & State", "#4A90E2", null);
        Category demoLearning = seedCategory("Learning", "#27AE60", demoUser);
        Category adminLearning = seedCategory("Learning", "#27AE60", adminUser);

        seedSubscriptions(demoUser, streaming, software, utilities, entertainment, productivity, demoLearning);
        seedSubscriptions(adminUser, software, utilities, entertainment, productivity, streaming, adminLearning);
        seedTaxObligations(demoUser);
        seedTaxObligations(adminUser);

        log.info("Database seeding completed successfully!");
    }

    private Role seedRole(String roleName) {
        return roleRepository.findByName(roleName)
                .orElseGet(() -> {
                    Role role = new Role(null, roleName);
                    log.info("Seeding role: {}", roleName);
                    return roleRepository.save(role);
                });
    }

    private User seedUser(
            String email, String rawPassword, boolean isPremium, String preferredCurrency, Set<Role> roles) {
        return userRepository.findByEmail(email)
                .map(user -> {
                    if (user.getPreferredCurrency() == null || user.getPreferredCurrency().isBlank()
                            || "BGN".equalsIgnoreCase(user.getPreferredCurrency())) {
                        user.setPreferredCurrency(preferredCurrency);
                    }
                    user.setVerified(true);
                    user.setPremium(isPremium);
                    user.getRoles().addAll(roles);
                    return userRepository.save(user);
                })
                .orElseGet(() -> {
                    User user = new User();
                    user.setEmail(email);
                    user.setPasswordHash(passwordEncoder.encode(rawPassword));
                    user.setPremium(isPremium);
                    user.setVerified(true);
                    user.setPreferredCurrency(preferredCurrency);
                    user.setRoles(new HashSet<>(roles));
                    log.info("Seeding user: {}", email);
                    return userRepository.save(user);
                });
    }

    private Category seedCategory(String name, String color, User user) {
        List<Category> existingCategories = categoryRepository.findByUserIdOrUserIsNull(
                user == null ? null : user.getId());
        return existingCategories.stream()
                .filter(category -> category.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElseGet(() -> {
                    Category category = new Category(null, name, color, user);
                    log.info("Seeding category: {}", name);
                    return categoryRepository.save(category);
                });
    }

    private void seedSubscriptions(
            User user,
            Category streaming,
            Category software,
            Category utilities,
            Category entertainment,
            Category productivity,
            Category learning) {
        seedSubscription(user, streaming, "Netflix Standard", "10.22", "EUR", BillingCycle.MONTHLY,
                3, 365, "Credit Card", SubscriptionStatus.ACTIVE, "Family account");
        seedSubscription(user, software, "IntelliJ IDEA Ultimate", "29.00", "EUR", BillingCycle.MONTHLY,
                11, 365, "Debit Card", SubscriptionStatus.ACTIVE, "Developer tools");
        seedSubscription(user, entertainment, "Spotify Premium", "10.99", "EUR", BillingCycle.MONTHLY,
                18, 365, "Credit Card", SubscriptionStatus.ACTIVE, "Music streaming");
        seedSubscription(user, streaming, "YouTube Premium", "12.99", "EUR", BillingCycle.MONTHLY,
                25, 365, "PayPal", SubscriptionStatus.ACTIVE, "Ad-free videos");
        seedSubscription(user, productivity, "Adobe Creative Cloud", "23.99", "EUR", BillingCycle.MONTHLY,
                6, 90, "Credit Card", SubscriptionStatus.PAUSED, "Paused while not in use");
        seedSubscription(user, utilities, "Cloud Storage", "2.99", "EUR", BillingCycle.MONTHLY,
                14, 365, "Debit Card", SubscriptionStatus.ACTIVE, "Personal backup");
        seedSubscription(user, learning, "Online Learning", "49.00", "EUR", BillingCycle.YEARLY,
                45, 365, "Credit Card", SubscriptionStatus.ACTIVE, "Annual learning plan");
        seedSubscription(user, entertainment, "Yoga Studio", "12.00", "USD", BillingCycle.WEEKLY,
                2, 90, "Credit Card", SubscriptionStatus.ACTIVE, "Weekly classes");
        seedSubscription(user, software, "Old VPN Plan", "59.99", "EUR", BillingCycle.YEARLY,
                -60, -30, "Credit Card", SubscriptionStatus.CANCELLED, "Cancelled last month");
    }

    private void seedSubscription(
            User user,
            Category category,
            String name,
            String price,
            String currency,
            BillingCycle billingCycle,
            int billingOffsetDays,
            int endOffsetDays,
            String paymentMethod,
            SubscriptionStatus status,
            String notes) {
        LocalDate today = LocalDate.now();
        Subscription subscription = subscriptionRepository.findByUserId(user.getId()).stream()
                .filter(existing -> existing.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElseGet(() -> new Subscription());

        if (subscription.getId() == null) {
            subscription.setUser(user);
            subscription.setCategory(category);
            subscription.setName(name);
            subscription.setPrice(new BigDecimal(price));
            subscription.setCurrency(currency);
            subscription.setBillingCycle(billingCycle);
            subscription.setStartDate(today.minusYears(1));
            subscription.setNextBillingDate(today.plusDays(billingOffsetDays));
            subscription.setEndDate(today.plusDays(endOffsetDays));
            subscription.setPaymentMethod(paymentMethod);
            subscription.setStatus(status);
            subscription.setNotes(notes);
            subscription = subscriptionRepository.save(subscription);
            log.info("Seeding subscription {} for {}", name, user.getEmail());
        } else if (subscription.getEndDate() == null) {
            subscription.setEndDate(today.plusDays(endOffsetDays));
            subscription = subscriptionRepository.save(subscription);
        }

        seedSubscriptionHistory(subscription);
        seedReminder(subscription);
    }

    private void seedSubscriptionHistory(Subscription subscription) {
        if (!statusChangeRepository.findBySubscriptionIdOrderByChangedAtDesc(subscription.getId()).isEmpty()) {
            return;
        }

        SubscriptionStatusChange change = new SubscriptionStatusChange();
        change.setSubscription(subscription);
        change.setToStatus(subscription.getStatus());
        statusChangeRepository.save(change);
    }

    private void seedReminder(Subscription subscription) {
        LocalDate previousBillingDate = subscription.getNextBillingDate().minusMonths(1);
        if (reminderRepository.existsBySubscriptionIdAndBillingDate(subscription.getId(), previousBillingDate)) {
            return;
        }

        reminderRepository.save(new SubscriptionReminder(subscription, previousBillingDate));
    }

    private void seedTaxObligations(User user) {
        seedTaxObligation(user, "Annual vehicle tax", "87.00", LocalDate.now().plusMonths(2), 14);
        seedTaxObligation(user, "Property tax", "240.00", LocalDate.now().plusMonths(4), 30);
        seedTaxObligation(user, "Road vignette", "49.00", LocalDate.now().plusMonths(6), 14);
        seedTaxObligation(user, "Quarterly estimated tax", "125.00", LocalDate.now().plusMonths(1), 7);
    }

    private void seedTaxObligation(
            User user, String title, String amount, LocalDate dueDate, int reminderDaysBefore) {
        boolean alreadySeeded = taxObligationRepository.findByUserId(user.getId()).stream()
                .anyMatch(obligation -> obligation.getTitle().equalsIgnoreCase(title));
        if (alreadySeeded) {
            return;
        }

        TaxObligation obligation = new TaxObligation(
                null, user, title, new BigDecimal(amount), dueDate, false, reminderDaysBefore);
        taxObligationRepository.save(obligation);
    }
}
