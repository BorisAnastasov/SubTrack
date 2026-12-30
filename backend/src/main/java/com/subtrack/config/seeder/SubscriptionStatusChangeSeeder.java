package com.subtrack.config.seeder;

import com.subtrack.entity.Subscription;
import com.subtrack.entity.SubscriptionStatusChange;
import com.subtrack.repository.SubscriptionStatusChangeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SubscriptionStatusChangeSeeder {

    private final SubscriptionStatusChangeRepository statusChangeRepository;

    public void seed(Subscription subscription) {
        if (statusChangeRepository.findBySubscriptionIdOrderByChangedAtDesc(subscription.getId()).isEmpty()) {
            SubscriptionStatusChange change = new SubscriptionStatusChange();
            change.setSubscription(subscription);
            change.setToStatus(subscription.getStatus());
            statusChangeRepository.save(change);
        }
    }
}
