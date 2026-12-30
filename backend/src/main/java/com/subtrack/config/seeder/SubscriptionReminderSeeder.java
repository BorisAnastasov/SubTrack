package com.subtrack.config.seeder;

import com.subtrack.entity.Subscription;
import com.subtrack.entity.SubscriptionReminder;
import com.subtrack.entity.enums.BillingCycle;
import com.subtrack.repository.SubscriptionReminderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
@RequiredArgsConstructor
public class SubscriptionReminderSeeder {

    private final SubscriptionReminderRepository reminderRepository;

    public void seed(Subscription subscription) {
        LocalDate billingDate = previousBillingDate(subscription);
        if (!reminderRepository.existsBySubscriptionIdAndBillingDate(subscription.getId(), billingDate)) {
            reminderRepository.save(new SubscriptionReminder(subscription, billingDate));
        }
    }

    private LocalDate previousBillingDate(Subscription subscription) {
        LocalDate nextBillingDate = subscription.getNextBillingDate();
        BillingCycle cycle = subscription.getBillingCycle();
        return switch (cycle) {
            case WEEKLY -> nextBillingDate.minusWeeks(1);
            case MONTHLY -> nextBillingDate.minusMonths(1);
            case YEARLY -> nextBillingDate.minusYears(1);
        };
    }
}
