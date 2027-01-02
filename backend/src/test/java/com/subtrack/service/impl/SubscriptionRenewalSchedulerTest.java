package com.subtrack.service.impl;

import com.subtrack.entity.Subscription;
import com.subtrack.entity.enums.BillingCycle;
import com.subtrack.entity.enums.SubscriptionStatus;
import com.subtrack.repository.SubscriptionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubscriptionRenewalSchedulerTest {

    @Mock
    private SubscriptionRepository subscriptionRepository;

    @InjectMocks
    private SubscriptionRenewalSchedulerImpl renewalScheduler;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(renewalScheduler, "renewalZone", "UTC");
    }

    @Test
    void testAdvanceDueBillingDatesSucceeds() {
        LocalDate today = LocalDate.now(ZoneId.of("UTC"));
        Subscription monthly = createSubscription(BillingCycle.MONTHLY, today.minusMonths(1));
        Subscription yearly = createSubscription(BillingCycle.YEARLY, today.minusYears(1));
        Subscription weekly = createSubscription(BillingCycle.WEEKLY, today.minusDays(8));
        when(subscriptionRepository.findByStatusAndNextBillingDateLessThanEqual(
                SubscriptionStatus.ACTIVE, today))
                .thenReturn(List.of(monthly, yearly, weekly));

        renewalScheduler.advanceDueBillingDates();

        assertEquals(today.plusMonths(1), monthly.getNextBillingDate());
        assertEquals(today.plusYears(1), yearly.getNextBillingDate());
        assertTrue(weekly.getNextBillingDate().isAfter(today));
        verify(subscriptionRepository).saveAll(List.of(monthly, yearly, weekly));
    }

    @Test
    void testAdvanceDueBillingDatesWithNoDueSubscriptionsSucceeds() {
        LocalDate today = LocalDate.now(ZoneId.of("UTC"));
        when(subscriptionRepository.findByStatusAndNextBillingDateLessThanEqual(
                SubscriptionStatus.ACTIVE, today))
                .thenReturn(List.of());

        renewalScheduler.advanceDueBillingDates();

        verify(subscriptionRepository, never()).saveAll(anyList());
    }

    private Subscription createSubscription(BillingCycle cycle, LocalDate billingDate) {
        Subscription subscription = new Subscription();
        subscription.setBillingCycle(cycle);
        subscription.setNextBillingDate(billingDate);
        return subscription;
    }
}
