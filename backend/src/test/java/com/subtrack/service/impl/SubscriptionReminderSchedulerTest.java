package com.subtrack.service.impl;

import com.subtrack.entity.Subscription;
import com.subtrack.entity.User;
import com.subtrack.entity.enums.SubscriptionStatus;
import com.subtrack.repository.SubscriptionReminderRepository;
import com.subtrack.repository.SubscriptionRepository;
import com.subtrack.service.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubscriptionReminderSchedulerTest {

    @Mock
    private SubscriptionRepository subscriptionRepository;

    @Mock
    private SubscriptionReminderRepository reminderRepository;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private SubscriptionReminderScheduler reminderScheduler;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(reminderScheduler, "daysBefore", 3);
        ReflectionTestUtils.setField(reminderScheduler, "reminderZone", "UTC");
    }

    @Test
    void testSendUpcomingRenewalRemindersSucceeds() {
        LocalDate today = LocalDate.now(ZoneId.of("UTC"));
        Subscription subscription = createSubscription(today.plusDays(2));
        when(subscriptionRepository.findByStatusAndNextBillingDateBetween(
                SubscriptionStatus.ACTIVE, today, today.plusDays(3)))
                .thenReturn(List.of(subscription));
        when(reminderRepository.existsBySubscriptionIdAndBillingDate(
                subscription.getId(), subscription.getNextBillingDate()))
                .thenReturn(false);

        reminderScheduler.sendUpcomingRenewalReminders();

        verify(emailService).sendRenewalDigestEmail(
                org.mockito.ArgumentMatchers.eq("sample@gmail.com"),
                org.mockito.ArgumentMatchers.anyList());
        verify(reminderRepository).saveAll(anyList());
    }

    @Test
    void testSendUpcomingRenewalRemindersWithNegativeDaysThrows() {
        ReflectionTestUtils.setField(reminderScheduler, "daysBefore", -1);

        assertThrows(
                IllegalStateException.class,
                () -> reminderScheduler.sendUpcomingRenewalReminders());
    }

    @Test
    void testSendUpcomingRenewalRemindersSkipsAlreadySentReminder() {
        LocalDate today = LocalDate.now(ZoneId.of("UTC"));
        Subscription subscription = createSubscription(today.plusDays(1));
        when(subscriptionRepository.findByStatusAndNextBillingDateBetween(
                SubscriptionStatus.ACTIVE, today, today.plusDays(3)))
                .thenReturn(List.of(subscription));
        when(reminderRepository.existsBySubscriptionIdAndBillingDate(
                subscription.getId(), subscription.getNextBillingDate()))
                .thenReturn(true);

        reminderScheduler.sendUpcomingRenewalReminders();

        org.mockito.Mockito.verifyNoInteractions(emailService);
        org.mockito.Mockito.verify(reminderRepository, org.mockito.Mockito.never())
                .saveAll(org.mockito.ArgumentMatchers.anyList());
    }

    @Test
    void testSendUpcomingRenewalRemindersEmailFailureDoesNotThrow() {
        LocalDate today = LocalDate.now(ZoneId.of("UTC"));
        Subscription subscription = createSubscription(today.plusDays(1));
        when(subscriptionRepository.findByStatusAndNextBillingDateBetween(
                SubscriptionStatus.ACTIVE, today, today.plusDays(3)))
                .thenReturn(List.of(subscription));
        when(reminderRepository.existsBySubscriptionIdAndBillingDate(
                subscription.getId(), subscription.getNextBillingDate()))
                .thenReturn(false);
        doThrow(new IllegalStateException("Mail unavailable"))
                .when(emailService).sendRenewalDigestEmail(
                        org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.anyList());

        reminderScheduler.sendUpcomingRenewalReminders();

        org.mockito.Mockito.verify(reminderRepository, org.mockito.Mockito.never())
                .saveAll(anyList());
    }

    private Subscription createSubscription(LocalDate billingDate) {
        User user = new User();
        user.setId(42L);
        user.setEmail("sample@gmail.com");
        Subscription subscription = new Subscription();
        subscription.setId(5L);
        subscription.setUser(user);
        subscription.setName("Streaming");
        subscription.setPrice(new BigDecimal("12.50"));
        subscription.setCurrency("EUR");
        subscription.setNextBillingDate(billingDate);
        return subscription;
    }
}
