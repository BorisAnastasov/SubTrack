package com.subtrack.service.impl;

import com.subtrack.dto.request.CreateSubscriptionRequest;
import com.subtrack.dto.response.SubscriptionResponse;
import com.subtrack.entity.Subscription;
import com.subtrack.entity.SubscriptionStatusChange;
import com.subtrack.entity.User;
import com.subtrack.entity.enums.BillingCycle;
import com.subtrack.entity.enums.SubscriptionStatus;
import com.subtrack.exception.UserNotFoundException;
import com.subtrack.repository.CategoryRepository;
import com.subtrack.repository.SubscriptionRepository;
import com.subtrack.repository.SubscriptionStatusChangeRepository;
import com.subtrack.repository.UserRepository;
import com.subtrack.service.ExchangeRateService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubscriptionServiceImplTest {

    @Mock
    private SubscriptionRepository subscriptionRepository;

    @Mock
    private SubscriptionStatusChangeRepository statusChangeRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ExchangeRateService exchangeRateService;

    @InjectMocks
    private SubscriptionServiceImpl service;

    @Test
    void createsSubscriptionAndRecordsInitialStatus() {
        Long userId = 1L;
        User user = new User();
        user.setId(userId);
        CreateSubscriptionRequest request = new CreateSubscriptionRequest(
                null,
                "Streaming service",
                new BigDecimal("12.99"),
                "EUR",
                BillingCycle.MONTHLY,
                LocalDate.of(2026, 12, 10),
                LocalDate.of(2026, 12, 10),
                "Visa",
                "Family plan");
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(invocation -> {
            Subscription subscription = invocation.getArgument(0);
            subscription.setId(42L);
            return subscription;
        });
        when(statusChangeRepository.findBySubscriptionIdOrderByChangedAtDesc(42L)).thenReturn(List.of());

        SubscriptionResponse response = service.createSubscription(userId, request);

        assertEquals(42L, response.id());
        assertEquals("Streaming service", response.name());
        assertEquals(new BigDecimal("12.99"), response.price());
        assertEquals("EUR", response.currency());
        assertEquals(BillingCycle.MONTHLY, response.billingCycle());
        assertEquals(LocalDate.of(2026, 12, 10), response.nextBillingDate());
        assertEquals("Visa", response.paymentMethod());
        assertEquals("Family plan", response.notes());
        assertEquals(SubscriptionStatus.ACTIVE, response.status());
        assertNotNull(response.statusHistory());
        assertEquals(0, response.statusHistory().size());

        verify(userRepository).findById(userId);
        verify(subscriptionRepository).save(any(Subscription.class));
        ArgumentCaptor<SubscriptionStatusChange> statusChangeCaptor =
                ArgumentCaptor.forClass(SubscriptionStatusChange.class);
        verify(statusChangeRepository).save(statusChangeCaptor.capture());
        SubscriptionStatusChange statusChange = statusChangeCaptor.getValue();
        assertNull(statusChange.getFromStatus());
        assertEquals(SubscriptionStatus.ACTIVE, statusChange.getToStatus());
        assertEquals(42L, statusChange.getSubscription().getId());
    }

    @Test
    void failsToCreateSubscriptionWhenUserNotFound() {
        CreateSubscriptionRequest request = mock();
        assertThrows(UserNotFoundException.class, () -> service.createSubscription(1L, request),
                "Create subscription with user not found should throw UserNotFoundException.");
    }

//    @Test
//    void rejectsEditingSubscriptionThatIsNotOwnedByUser() {
//        Long userId = 1L;
//        User user = new User();
//        user.setId(userId);
//        Long subId = 2L;
//        LocalDate nextBillingDate = mock();
//        Subscription subscription = new Subscription(subId, user,null , "Netflix Standard", new BigDecimal("10.00"), "EUR", BillingCycle.MONTHLY,
//               null,null , 365, "Credit Card", SubscriptionStatus.ACTIVE, "Family account");
//        );
//
//
//        Long sub = mock();
//        UpdateSubscriptionRequest request = mock();
//        assertThrows(SubscriptionNotFoundException.class,
//                () -> service.editSubscription(user, sub, request),
//                "Editing a sub that is not owned by user should throw SubscriptionNotFoundException.");
//    }

    @Test
    void filtersAndSortsSubscriptionsForUser() {
        fail("TODO: implement this test");
    }

    @Test
    void rejectsSearchWhenFromDateIsAfterToDate() {
        fail("TODO: implement this test");
    }

    @Test
    void rejectsUnsupportedUpcomingSubscriptionWindow() {
        fail("TODO: implement this test");
    }

    @Test
    void updatesStatusAndRecordsStatusChange() {
        fail("TODO: implement this test");
    }

    @Test
    void calculatesSummaryTotalsAcrossBillingCyclesAndCategories() {
        fail("TODO: implement this test");
    }

    @Test
    void convertsSummaryTotalsToRequestedDisplayCurrency() {
        fail("TODO: implement this test");
    }

    @Test
    void exportsSubscriptionsAsCsv() {
        fail("TODO: implement this test");
    }
}
