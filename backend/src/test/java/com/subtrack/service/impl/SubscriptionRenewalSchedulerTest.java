package com.subtrack.service.impl;

import com.subtrack.entity.Subscription;
import com.subtrack.entity.enums.BillingCycle;
import com.subtrack.entity.enums.SubscriptionStatus;
import com.subtrack.repository.SubscriptionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubscriptionRenewalSchedulerTest {

    @Mock
    private SubscriptionRepository subscriptionRepository;

    @ParameterizedTest
    @EnumSource(BillingCycle.class)
    void advancesDueDateByItsBillingCycle(BillingCycle billingCycle) {
        LocalDate today = LocalDate.now(ZoneId.of("UTC"));
        Subscription subscription = createSubscription(billingCycle, today);
        when(subscriptionRepository.findByStatusAndNextBillingDateLessThanEqual(
                SubscriptionStatus.ACTIVE, today)).thenReturn(List.of(subscription));
        SubscriptionRenewalScheduler scheduler = new SubscriptionRenewalScheduler(subscriptionRepository);
        ReflectionTestUtils.setField(scheduler, "renewalZone", "UTC");

        scheduler.advanceDueBillingDates();

        LocalDate expected = switch (billingCycle) {
            case WEEKLY -> today.plusWeeks(1);
            case MONTHLY -> today.plusMonths(1);
            case YEARLY -> today.plusYears(1);
        };
        assertEquals(expected, subscription.getNextBillingDate());
        verify(subscriptionRepository).saveAll(List.of(subscription));
    }

    @Test
    void advancesOverdueSubscriptionUntilItsBillingDateIsInTheFuture() {
        LocalDate today = LocalDate.now(ZoneId.of("UTC"));
        Subscription subscription = createSubscription(BillingCycle.WEEKLY, today.minusWeeks(4));
        when(subscriptionRepository.findByStatusAndNextBillingDateLessThanEqual(
                SubscriptionStatus.ACTIVE, today)).thenReturn(List.of(subscription));
        SubscriptionRenewalScheduler scheduler = new SubscriptionRenewalScheduler(subscriptionRepository);
        ReflectionTestUtils.setField(scheduler, "renewalZone", "UTC");

        scheduler.advanceDueBillingDates();

        assertEquals(today.plusWeeks(1), subscription.getNextBillingDate());
        assertTrue(subscription.getNextBillingDate().isAfter(today));
        verify(subscriptionRepository).saveAll(List.of(subscription));
    }

    private Subscription createSubscription(BillingCycle billingCycle, LocalDate nextBillingDate) {
        Subscription subscription = new Subscription();
        subscription.setBillingCycle(billingCycle);
        subscription.setNextBillingDate(nextBillingDate);
        subscription.setStatus(SubscriptionStatus.ACTIVE);
        return subscription;
    }
}
