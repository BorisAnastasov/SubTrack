package com.subtrack.service.impl;

import com.subtrack.entity.Subscription;
import com.subtrack.entity.enums.SubscriptionStatus;
import com.subtrack.repository.SubscriptionRepository;
import com.subtrack.service.SubscriptionRenewalScheduler;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SubscriptionRenewalSchedulerImpl implements SubscriptionRenewalScheduler {

    private final SubscriptionRepository subscriptionRepository;

    @Value("${app.subscriptions.renewal-zone:UTC}")
    private String renewalZone;

    @Scheduled(
            cron = "${app.subscriptions.renewal-cron:0 0 12 * * *}",
            zone = "${app.subscriptions.renewal-zone:UTC}"
    )
    @Transactional
    @Override
    public void advanceDueBillingDates() {
        LocalDate today = LocalDate.now(ZoneId.of(renewalZone));
        List<Subscription> dueSubscriptions =
                subscriptionRepository.findByStatusAndNextBillingDateLessThanEqual(
                        SubscriptionStatus.ACTIVE, today);
        if (dueSubscriptions.isEmpty()) {
            return;
        }

        for (Subscription subscription : dueSubscriptions) {
            LocalDate nextBillingDate = subscription.getNextBillingDate();
            while (!nextBillingDate.isAfter(today)) {
                nextBillingDate = switch (subscription.getBillingCycle()) {
                    case WEEKLY -> nextBillingDate.plusWeeks(1);
                    case MONTHLY -> nextBillingDate.plusMonths(1);
                    case YEARLY -> nextBillingDate.plusYears(1);
                };
            }
            subscription.setNextBillingDate(nextBillingDate);
        }

        subscriptionRepository.saveAll(dueSubscriptions);
    }
}
