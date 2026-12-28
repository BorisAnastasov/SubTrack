package com.subtrack.config;

import com.subtrack.config.seeder.CategorySeeder;
import com.subtrack.config.seeder.RoleSeeder;
import com.subtrack.config.seeder.SubscriptionReminderSeeder;
import com.subtrack.config.seeder.SubscriptionSeeder;
import com.subtrack.config.seeder.SubscriptionStatusChangeSeeder;
import com.subtrack.config.seeder.TaxObligationSeeder;
import com.subtrack.config.seeder.UserSeeder;
import com.subtrack.entity.Category;
import com.subtrack.entity.Role;
import com.subtrack.entity.Subscription;
import com.subtrack.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class DatabaseSeeder implements CommandLineRunner {

    private final RoleSeeder roleSeeder;
    private final UserSeeder userSeeder;
    private final CategorySeeder categorySeeder;
    private final SubscriptionSeeder subscriptionSeeder;
    private final SubscriptionReminderSeeder reminderSeeder;
    private final SubscriptionStatusChangeSeeder statusChangeSeeder;
    private final TaxObligationSeeder taxObligationSeeder;

    @Override
    @Transactional
    public void run(String... args) {
        log.info("Starting database seeding process...");

        Map<String, Role> roles = roleSeeder.seed();
        List<User> users = userSeeder.seed(roles);
        Map<String, Map<String, Category>> categories = categorySeeder.seed(users);

        List<Subscription> subscriptions = users.stream()
                .flatMap(user -> subscriptionSeeder.seed(user, categories.get(user.getEmail())).stream())
                .toList();
        subscriptions.forEach(subscription -> {
            statusChangeSeeder.seed(subscription);
            reminderSeeder.seed(subscription);
        });
        taxObligationSeeder.seed(users);

        log.info("Database seeding completed successfully!");
    }
}
