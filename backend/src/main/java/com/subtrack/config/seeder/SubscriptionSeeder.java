package com.subtrack.config.seeder;

import com.subtrack.entity.Category;
import com.subtrack.entity.Subscription;
import com.subtrack.entity.User;
import com.subtrack.entity.enums.BillingCycle;
import com.subtrack.entity.enums.SubscriptionStatus;
import com.subtrack.repository.SubscriptionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class SubscriptionSeeder {

    private static final List<SubscriptionData> SUBSCRIPTIONS = List.of(
            new SubscriptionData("Netflix Standard", "10.22", "EUR", "Streaming", BillingCycle.MONTHLY,
                    3, 365, "Credit Card", SubscriptionStatus.ACTIVE, "Family account"),
            new SubscriptionData("IntelliJ IDEA Ultimate", "29.00", "EUR", "Software & Tools",
                    BillingCycle.MONTHLY, 11, 365, "Debit Card", SubscriptionStatus.ACTIVE, "Developer tools"),
            new SubscriptionData("Spotify Premium", "10.99", "EUR", "Entertainment", BillingCycle.MONTHLY,
                    18, 365, "Credit Card", SubscriptionStatus.ACTIVE, "Music streaming"),
            new SubscriptionData("YouTube Premium", "12.99", "EUR", "Streaming", BillingCycle.MONTHLY,
                    25, 365, "PayPal", SubscriptionStatus.ACTIVE, "Ad-free videos"),
            new SubscriptionData("Adobe Creative Cloud", "23.99", "EUR", "Productivity",
                    BillingCycle.MONTHLY, 6, 90, "Credit Card", SubscriptionStatus.PAUSED,
                    "Paused while not in use"),
            new SubscriptionData("Cloud Storage", "2.99", "EUR", "Utilities", BillingCycle.MONTHLY,
                    14, 365, "Debit Card", SubscriptionStatus.ACTIVE, "Personal backup"),
            new SubscriptionData("Online Learning", "49.00", "EUR", "Learning", BillingCycle.YEARLY,
                    45, 365, "Credit Card", SubscriptionStatus.ACTIVE, "Annual learning plan"),
            new SubscriptionData("Yoga Studio", "12.00", "USD", "Health & Fitness", BillingCycle.WEEKLY,
                    2, 90, "Credit Card", SubscriptionStatus.ACTIVE, "Weekly classes"),
            new SubscriptionData("Old VPN Plan", "59.99", "EUR", "Software & Tools", BillingCycle.YEARLY,
                    -60, -30, "Credit Card", SubscriptionStatus.CANCELLED, "Cancelled last month"),
            new SubscriptionData("Mobile Plan", "19.99", "EUR", "Mobile & Internet", BillingCycle.MONTHLY,
                    8, 365, "Direct Debit", SubscriptionStatus.ACTIVE, "Phone and data plan"),
            new SubscriptionData("Gym Membership", "35.00", "EUR", "Health & Fitness", BillingCycle.MONTHLY,
                    12, 365, "Debit Card", SubscriptionStatus.ACTIVE, "Local fitness club"),
            new SubscriptionData("Game Pass", "14.99", "EUR", "Gaming", BillingCycle.MONTHLY,
                    20, 365, "Credit Card", SubscriptionStatus.ACTIVE, "Console game subscription"),
            new SubscriptionData("Digital News", "8.50", "EUR", "News & Media", BillingCycle.MONTHLY,
                    16, 365, "PayPal", SubscriptionStatus.ACTIVE, "Digital newspaper"),
            new SubscriptionData("Amazon Prime", "49.90", "EUR", "Shopping", BillingCycle.YEARLY,
                    32, 365, "Credit Card", SubscriptionStatus.ACTIVE, "Annual delivery membership"),
            new SubscriptionData("Cloud Backup Pro", "5.49", "USD", "Software & Tools",
                    BillingCycle.MONTHLY, 27, 365, "Debit Card", SubscriptionStatus.ACTIVE,
                    "Encrypted device backup"),
            new SubscriptionData("Disney+", "8.99", "EUR", "Streaming", BillingCycle.MONTHLY,
                    5, 365, "PayPal", SubscriptionStatus.ACTIVE, "Movies and family shows"),
            new SubscriptionData("Max", "9.99", "EUR", "Streaming", BillingCycle.MONTHLY,
                    21, 365, "Credit Card", SubscriptionStatus.ACTIVE, "Series and films"),
            new SubscriptionData("Apple Music", "10.99", "EUR", "Entertainment", BillingCycle.MONTHLY,
                    9, 365, "Mobile Wallet", SubscriptionStatus.ACTIVE, "Individual music plan"),
            new SubscriptionData("Dropbox Plus", "11.99", "EUR", "Utilities", BillingCycle.YEARLY,
                    72, 365, "Credit Card", SubscriptionStatus.ACTIVE, "Cloud file storage"),
            new SubscriptionData("Google One", "2.49", "EUR", "Utilities", BillingCycle.MONTHLY,
                    4, 365, "Debit Card", SubscriptionStatus.ACTIVE, "Extra cloud storage"),
            new SubscriptionData("Microsoft 365", "69.99", "EUR", "Productivity", BillingCycle.YEARLY,
                    115, 365, "Credit Card", SubscriptionStatus.ACTIVE, "Personal office plan"),
            new SubscriptionData("GitHub Copilot", "10.00", "USD", "Software & Tools",
                    BillingCycle.MONTHLY, 16, 365, "Credit Card", SubscriptionStatus.ACTIVE,
                    "AI coding assistant"),
            new SubscriptionData("Figma Professional", "15.00", "USD", "Productivity",
                    BillingCycle.MONTHLY, 24, 365, "Credit Card", SubscriptionStatus.ACTIVE,
                    "Design collaboration"),
            new SubscriptionData("Notion Plus", "10.00", "EUR", "Productivity", BillingCycle.MONTHLY,
                    13, 365, "PayPal", SubscriptionStatus.ACTIVE, "Personal workspace"),
            new SubscriptionData("Coursera Plus", "59.00", "EUR", "Learning", BillingCycle.MONTHLY,
                    29, 365, "Credit Card", SubscriptionStatus.ACTIVE, "Online courses"),
            new SubscriptionData("Headspace", "5.99", "EUR", "Health & Fitness",
                    BillingCycle.MONTHLY, 7, 365, "Debit Card", SubscriptionStatus.ACTIVE,
                    "Mindfulness and sleep"),
            new SubscriptionData("Strava", "11.99", "EUR", "Health & Fitness", BillingCycle.MONTHLY,
                    19, 365, "Credit Card", SubscriptionStatus.ACTIVE, "Running and cycling"),
            new SubscriptionData("Nintendo Switch Online", "19.99", "EUR", "Gaming",
                    BillingCycle.YEARLY, 58, 365, "Credit Card", SubscriptionStatus.ACTIVE,
                    "Online play and classic games"),
            new SubscriptionData("Audible", "9.99", "EUR", "Entertainment", BillingCycle.MONTHLY,
                    2, 365, "PayPal", SubscriptionStatus.PAUSED, "Paused during exam season"),
            new SubscriptionData("The Daily Journal", "6.50", "EUR", "News & Media",
                    BillingCycle.MONTHLY, 10, 365, "Debit Card", SubscriptionStatus.ACTIVE,
                    "Digital news subscription"),
            new SubscriptionData("Home Internet", "29.90", "EUR", "Mobile & Internet",
                    BillingCycle.MONTHLY, 6, 365, "Direct Debit", SubscriptionStatus.ACTIVE,
                    "Fiber broadband"),
            new SubscriptionData("Old Music Service", "7.99", "EUR", "Entertainment",
                    BillingCycle.MONTHLY, -35, -20, "Credit Card", SubscriptionStatus.CANCELLED,
                    "Cancelled after switching services"));

    private final SubscriptionRepository subscriptionRepository;

    public List<Subscription> seed(User user, Map<String, Category> categories) {
        return SUBSCRIPTIONS.stream()
                .map(data -> seedSubscription(user, categories.get(data.category()), data))
                .toList();
    }

    private Subscription seedSubscription(User user, Category category, SubscriptionData data) {
        LocalDate today = LocalDate.now();
        Subscription subscription = subscriptionRepository.findByUserId(user.getId()).stream()
                .filter(existing -> existing.getName().equalsIgnoreCase(data.name()))
                .findFirst()
                .orElseGet(Subscription::new);

        if (subscription.getId() == null) {
            subscription.setUser(user);
            subscription.setCategory(category);
            subscription.setName(data.name());
            subscription.setPrice(new BigDecimal(data.price()));
            subscription.setCurrency(data.currency());
            subscription.setBillingCycle(data.billingCycle());
            subscription.setStartDate(today.minusYears(1));
            subscription.setNextBillingDate(today.plusDays(data.billingOffsetDays()));
            subscription.setEndDate(today.plusDays(data.endOffsetDays()));
            subscription.setPaymentMethod(data.paymentMethod());
            subscription.setStatus(data.status());
            subscription.setNotes(data.notes());
            subscription = subscriptionRepository.save(subscription);
            log.info("Seeding subscription {} for {}", data.name(), user.getEmail());
        } else if (subscription.getEndDate() == null) {
            subscription.setEndDate(today.plusDays(data.endOffsetDays()));
            subscription = subscriptionRepository.save(subscription);
        }
        return subscription;
    }

    private record SubscriptionData(
            String name,
            String price,
            String currency,
            String category,
            BillingCycle billingCycle,
            int billingOffsetDays,
            int endOffsetDays,
            String paymentMethod,
            SubscriptionStatus status,
            String notes) {
    }
}
