package com.subtrack.service.impl;

import com.subtrack.dto.enums.DirectionSortBy;
import com.subtrack.dto.enums.SubscriptionSortBy;
import com.subtrack.dto.request.CreateSubscriptionRequest;
import com.subtrack.dto.request.SubscriptionFilterRequest;
import com.subtrack.dto.request.UpdateSubscriptionRequest;
import com.subtrack.dto.response.CurrencyConversionResponse;
import com.subtrack.dto.response.SubscriptionResponse;
import com.subtrack.dto.response.SubscriptionSummaryResponse;
import com.subtrack.entity.Category;
import com.subtrack.entity.Subscription;
import com.subtrack.entity.SubscriptionStatusChange;
import com.subtrack.entity.User;
import com.subtrack.entity.enums.BillingCycle;
import com.subtrack.entity.enums.SubscriptionStatus;
import com.subtrack.exception.validation.DateRangeInvalidException;
import com.subtrack.exception.validation.InvalidUpcomingDaysException;
import com.subtrack.exception.category.CategoryNotFoundException;
import com.subtrack.exception.sub.SubscriptionNotFoundException;
import com.subtrack.exception.user.UserNotFoundException;
import com.subtrack.repository.CategoryRepository;
import com.subtrack.repository.SubscriptionReminderRepository;
import com.subtrack.repository.SubscriptionRepository;
import com.subtrack.repository.SubscriptionStatusChangeRepository;
import com.subtrack.repository.UserRepository;
import com.subtrack.service.ExchangeRateService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubscriptionServiceImplTest {

    @Mock
    private SubscriptionRepository subscriptionRepository;

    @Mock
    private SubscriptionReminderRepository reminderRepository;

    @Mock
    private SubscriptionStatusChangeRepository statusChangeRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ExchangeRateService exchangeRateService;

    @InjectMocks
    private SubscriptionServiceImpl subscriptionService;

    @Test
    void testDeleteSubscriptionDeletesOwnedSubscriptionAndRelatedData() {
        Subscription subscription = createSubscription();
        when(subscriptionRepository.findByIdAndUserId(subscription.getId(), 42L))
                .thenReturn(Optional.of(subscription));

        subscriptionService.deleteSubscription(42L, subscription.getId());

        verify(reminderRepository).deleteAllBySubscriptionId(subscription.getId());
        verify(statusChangeRepository).deleteAllBySubscriptionId(subscription.getId());
        verify(subscriptionRepository).delete(subscription);
    }

    @Test
    void testSearchSubscriptionsSucceeds() {
        Subscription subscription = createSubscription();
        subscription.setName("Video service");
        when(subscriptionRepository.findByUserId(42L)).thenReturn(List.of(subscription));
        when(statusChangeRepository.findBySubscriptionIdOrderByChangedAtDesc(subscription.getId()))
                .thenReturn(List.of());

        List<SubscriptionResponse> response = subscriptionService.searchSubscriptions(
                new SubscriptionFilterRequest(
                        42L, "video", null, null, null, null, null, null, null));

        assertEquals(1, response.size());
        assertEquals("Video service", response.getFirst().name());
    }

    @Test
    void testSearchSubscriptionsAppliesFiltersAndAllSortOptions() {
        Subscription matches = createSubscription();
        matches.setNextBillingDate(LocalDate.now().plusDays(10));
        Subscription differentStatus = createSubscription();
        differentStatus.setStatus(SubscriptionStatus.PAUSED);
        Subscription differentCategory = createSubscription();
        differentCategory.setCategory(null);
        Subscription differentCycle = createSubscription();
        differentCycle.setBillingCycle(BillingCycle.YEARLY);
        Subscription beforeDate = createSubscription();
        beforeDate.setNextBillingDate(LocalDate.now().minusDays(1));
        Subscription afterDate = createSubscription();
        afterDate.setNextBillingDate(LocalDate.now().plusDays(40));
        when(subscriptionRepository.findByUserId(42L)).thenReturn(
                List.of(matches, differentStatus, differentCategory, differentCycle, beforeDate, afterDate));
        when(statusChangeRepository.findBySubscriptionIdOrderByChangedAtDesc(5L)).thenReturn(List.of());

        var filtered = subscriptionService.searchSubscriptions(new SubscriptionFilterRequest(
                42L, " personal ", SubscriptionStatus.ACTIVE, 1L, BillingCycle.MONTHLY,
                LocalDate.now(), LocalDate.now().plusDays(30),
                SubscriptionSortBy.NAME, DirectionSortBy.ASCENDING));
        assertEquals(1, filtered.size());
        assertEquals("Streaming", filtered.getFirst().name());

        for (SubscriptionSortBy sortBy : SubscriptionSortBy.values()) {
            var sorted = subscriptionService.searchSubscriptions(new SubscriptionFilterRequest(
                    42L, null, null, null, null, null, null,
                    sortBy, DirectionSortBy.DESCENDING));
            assertEquals(6, sorted.size());
        }
    }

    @Test
    void testSearchSubscriptionsMatchesPaymentNotesAndNoSearchResult() {
        Subscription subscription = createSubscription();
        when(subscriptionRepository.findByUserId(42L)).thenReturn(List.of(subscription));
        when(statusChangeRepository.findBySubscriptionIdOrderByChangedAtDesc(5L)).thenReturn(List.of());

        for (String search : List.of("card", "notes", "personal")) {
            assertEquals(1, subscriptionService.searchSubscriptions(new SubscriptionFilterRequest(
                    42L, search, null, null, null, null, null, null, null)).size());
        }
        assertTrue(subscriptionService.searchSubscriptions(new SubscriptionFilterRequest(
                42L, "no match", null, null, null, null, null, null, null)).isEmpty());
        assertEquals(1, subscriptionService.searchSubscriptions(new SubscriptionFilterRequest(
                42L, "   ", null, null, null, null, null, null, null)).size());
    }

    @Test
    void testSearchSubscriptionsReversedDateRangeThrows() {
        SubscriptionFilterRequest request = new SubscriptionFilterRequest(
                42L, null, null, null, null,
                LocalDate.now().plusDays(10), LocalDate.now(), null, null);

        assertThrows(
                DateRangeInvalidException.class,
                () -> subscriptionService.searchSubscriptions(request));
    }

    @Test
    void testGetUpcomingSubscriptionsInvalidDaysThrows() {
        assertThrows(
                InvalidUpcomingDaysException.class,
                () -> subscriptionService.getUpcomingSubscriptions(42L, 14));
    }

    @Test
    void testGetUpcomingSubscriptionsAcceptsSupportedWindows() {
        when(subscriptionRepository.findByUserId(42L)).thenReturn(List.of());

        for (int days : List.of(SubscriptionServiceImpl.WEEK_DAYS,
                SubscriptionServiceImpl.MONTH_DAYS, SubscriptionServiceImpl.THREE_MONTHS_DAYS)) {
            assertTrue(subscriptionService.getUpcomingSubscriptions(42L, days).isEmpty());
        }
    }

    @Test
    void testGetSummarySucceeds() {
        Subscription subscription = createSubscription();
        subscription.setBillingCycle(BillingCycle.MONTHLY);
        subscription.setPrice(new BigDecimal("12.50"));
        when(subscriptionRepository.findByUserIdAndStatus(42L, SubscriptionStatus.ACTIVE))
                .thenReturn(List.of(subscription));

        SubscriptionSummaryResponse summary = subscriptionService.getSummary(42L);

        assertEquals(new BigDecimal("12.50"), summary.monthlyCost().getFirst().amount());
        assertEquals(new BigDecimal("150.00"), summary.annualCost().getFirst().amount());
        assertEquals(1, summary.spendingByCategory().size());
    }

    @Test
    void testGetSummaryWithDisplayCurrencySucceeds() {
        Subscription subscription = createSubscription();
        subscription.setCurrency("USD");
        when(subscriptionRepository.findByUserIdAndStatus(42L, SubscriptionStatus.ACTIVE))
                .thenReturn(List.of(subscription));
        when(exchangeRateService.convert(
                new BigDecimal("12.50"), "USD", "EUR"))
                .thenReturn(new CurrencyConversionResponse(
                        new BigDecimal("12.50"), "USD",
                        new BigDecimal("11.50"), "EUR",
                        new BigDecimal("0.92"), LocalDate.now()));
        when(exchangeRateService.convert(
                new BigDecimal("150.00"), "USD", "EUR"))
                .thenReturn(new CurrencyConversionResponse(
                        new BigDecimal("150.00"), "USD",
                        new BigDecimal("138.00"), "EUR",
                        new BigDecimal("0.92"), LocalDate.now()));

        SubscriptionSummaryResponse summary = subscriptionService.getSummary(42L, " eur ");

        assertEquals("EUR", summary.displayCurrency());
        assertEquals("EUR", summary.monthlyCost().getFirst().currency());
    }

    @Test
    void testGetSummaryCoversWeeklyYearlyAndUncategorizedSubscriptions() {
        Subscription weekly = createSubscription();
        weekly.setCategory(null);
        weekly.setPrice(new BigDecimal("10.00"));
        weekly.setBillingCycle(BillingCycle.WEEKLY);
        Subscription yearly = createSubscription();
        yearly.setId(6L);
        yearly.setCategory(null);
        yearly.setPrice(new BigDecimal("120.00"));
        yearly.setBillingCycle(BillingCycle.YEARLY);
        when(subscriptionRepository.findByUserIdAndStatus(42L, SubscriptionStatus.ACTIVE))
                .thenReturn(List.of(weekly, yearly));

        SubscriptionSummaryResponse summary = subscriptionService.getSummary(42L, "  ");

        assertNull(summary.displayCurrency());
        assertEquals(new BigDecimal("53.33"), summary.monthlyCost().getFirst().amount());
        assertEquals(new BigDecimal("640.00"), summary.annualCost().getFirst().amount());
        assertEquals("Uncategorized", summary.spendingByCategory().getFirst().categoryName());
        assertEquals(new BigDecimal("53.33"), summary.spendingByCategory().getFirst().monthlyCost());
    }

    @Test
    void testExportSubscriptionsSucceeds() {
        Subscription subscription = createSubscription();
        subscription.setName("Video \"premium\"");
        when(subscriptionRepository.findByUserId(42L)).thenReturn(List.of(subscription));

        String csv = subscriptionService.exportSubscriptions(42L);

        assertTrue(csv.startsWith("name,price,currency,billingCycle"));
        assertTrue(csv.contains("\"Video \"\"premium\"\"\""));
        assertTrue(csv.contains("EUR"));
    }

    @Test
    void testExportSubscriptionsHandlesNullOptionalFields() {
        Subscription subscription = createSubscription();
        subscription.setStartDate(null);
        subscription.setPaymentMethod(null);
        subscription.setNotes(null);
        when(subscriptionRepository.findByUserId(42L)).thenReturn(List.of(subscription));

        String csv = subscriptionService.exportSubscriptions(42L);

        assertTrue(csv.contains(",,\"Personal\",\"ACTIVE\",\n"));
    }

    @Test
    void testCreateSubscriptionSucceeds() {
        User user = createUser();
        CreateSubscriptionRequest request = new CreateSubscriptionRequest(
                null, "Streaming", new BigDecimal("12.50"), "EUR",
                BillingCycle.MONTHLY, LocalDate.now(), LocalDate.now().plusMonths(1),
                "Card", "Notes");
        when(userRepository.findById(42L)).thenReturn(Optional.of(user));
        when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(invocation -> {
            Subscription subscription = invocation.getArgument(0);
            subscription.setId(5L);
            return subscription;
        });
        when(statusChangeRepository.findBySubscriptionIdOrderByChangedAtDesc(5L))
                .thenReturn(List.of());

        SubscriptionResponse response =
                subscriptionService.createSubscription(42L, request);

        assertEquals(5L, response.id());
        assertEquals("Streaming", response.name());
        assertEquals(SubscriptionStatus.ACTIVE, response.status());
        verify(statusChangeRepository).save(any(SubscriptionStatusChange.class));
    }

    @Test
    void testCreateSubscriptionUserNotFoundThrows() {
        CreateSubscriptionRequest request = new CreateSubscriptionRequest(
                null, "Streaming", new BigDecimal("12.50"), "EUR",
                BillingCycle.MONTHLY, LocalDate.now(), LocalDate.now().plusMonths(1),
                null, null);
        when(userRepository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(
                UserNotFoundException.class,
                () -> subscriptionService.createSubscription(42L, request));
    }

    @Test
    void testEditSubscriptionSucceeds() {
        Subscription subscription = createSubscription();
        UpdateSubscriptionRequest request = new UpdateSubscriptionRequest(
                null, "Updated", new BigDecimal("20.00"), "USD",
                BillingCycle.YEARLY, null, LocalDate.now().plusMonths(12),
                "PayPal", SubscriptionStatus.PAUSED, "Updated notes");
        when(subscriptionRepository.findByIdAndUserId(5L, 42L))
                .thenReturn(Optional.of(subscription));
        when(statusChangeRepository.findBySubscriptionIdOrderByChangedAtDesc(5L))
                .thenReturn(List.of());
        when(subscriptionRepository.save(subscription)).thenReturn(subscription);

        SubscriptionResponse response =
                subscriptionService.editSubscription(42L, 5L, request);

        assertEquals("Updated", response.name());
        assertEquals(new BigDecimal("20.00"), response.price());
        assertEquals(SubscriptionStatus.PAUSED, response.status());
        verify(statusChangeRepository).save(any(SubscriptionStatusChange.class));
    }

    @Test
    void testEditSubscriptionNotFoundThrows() {
        when(subscriptionRepository.findByIdAndUserId(5L, 42L))
                .thenReturn(Optional.empty());

        assertThrows(
                SubscriptionNotFoundException.class,
                () -> subscriptionService.editSubscription(
                        42L, 5L,
                        new UpdateSubscriptionRequest(
                                null, null, null, null, null, null,
                                null, null, null, null)));
    }

    @Test
    void testEditSubscriptionCategoryNotFoundThrows() {
        Subscription subscription = createSubscription();
        when(subscriptionRepository.findByIdAndUserId(5L, 42L))
                .thenReturn(Optional.of(subscription));
        when(categoryRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(
                CategoryNotFoundException.class,
                () -> subscriptionService.editSubscription(
                        42L, 5L,
                        new UpdateSubscriptionRequest(
                                9L, null, null, null, null, null,
                                null, null, null, null)));
    }

    @Test
    void testEditSubscriptionClearsBlankOptionalFieldsAndCategory() {
        Subscription subscription = createSubscription();
        when(subscriptionRepository.findByIdAndUserId(5L, 42L))
                .thenReturn(Optional.of(subscription));
        when(subscriptionRepository.save(subscription)).thenReturn(subscription);
        when(statusChangeRepository.findBySubscriptionIdOrderByChangedAtDesc(5L))
                .thenReturn(List.of());

        SubscriptionResponse response = subscriptionService.editSubscription(
                42L, 5L, new UpdateSubscriptionRequest(
                        null, null, null, null, null, null, null, "", null, "   "));

        assertNull(response.categoryId());
        assertNull(response.paymentMethod());
        assertNull(response.notes());
        verify(statusChangeRepository, never()).save(any(SubscriptionStatusChange.class));
    }

    @Test
    void testEditSubscriptionAcceptsSharedCategory() {
        Subscription subscription = createSubscription();
        Category sharedCategory = new Category(9L, "Shared", "#abcdef", null);
        when(subscriptionRepository.findByIdAndUserId(5L, 42L))
                .thenReturn(Optional.of(subscription));
        when(categoryRepository.findById(9L)).thenReturn(Optional.of(sharedCategory));
        when(subscriptionRepository.save(subscription)).thenReturn(subscription);
        when(statusChangeRepository.findBySubscriptionIdOrderByChangedAtDesc(5L))
                .thenReturn(List.of());

        SubscriptionResponse response = subscriptionService.editSubscription(
                42L, 5L, new UpdateSubscriptionRequest(
                        9L, null, null, null, null, null, null, null, null, null));

        assertEquals(9L, response.categoryId());
        assertEquals("Shared", response.categoryName());
    }

    @Test
    void testUpdateStatusSucceeds() {
        Subscription subscription = createSubscription();
        when(subscriptionRepository.findByIdAndUserId(5L, 42L))
                .thenReturn(Optional.of(subscription));
        when(statusChangeRepository.findBySubscriptionIdOrderByChangedAtDesc(5L))
                .thenReturn(List.of());

        SubscriptionResponse response = subscriptionService.updateStatus(
                42L, 5L, SubscriptionStatus.CANCELLED);

        assertEquals(SubscriptionStatus.CANCELLED, response.status());
        verify(subscriptionRepository).save(subscription);
        verify(statusChangeRepository).save(any(SubscriptionStatusChange.class));
    }

    @Test
    void testUpdateStatusWhenUnchangedDoesNotSave() {
        Subscription subscription = createSubscription();
        when(subscriptionRepository.findByIdAndUserId(5L, 42L))
                .thenReturn(Optional.of(subscription));
        when(statusChangeRepository.findBySubscriptionIdOrderByChangedAtDesc(5L))
                .thenReturn(List.of());

        SubscriptionResponse response = subscriptionService.updateStatus(
                42L, 5L, SubscriptionStatus.ACTIVE);

        assertEquals(SubscriptionStatus.ACTIVE, response.status());
        verify(subscriptionRepository, never()).save(subscription);
        verify(statusChangeRepository, never()).save(any(SubscriptionStatusChange.class));
    }

    @Test
    void testUpdateStatusTrimsOldHistoryWhenLimitReached() {
        Subscription subscription = createSubscription();
        List<SubscriptionStatusChange> history = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            history.add(new SubscriptionStatusChange());
        }
        SubscriptionStatusChange oldestChange = history.getLast();
        when(subscriptionRepository.findByIdAndUserId(5L, 42L))
                .thenReturn(Optional.of(subscription));
        when(statusChangeRepository.findBySubscriptionIdOrderByChangedAtDesc(5L))
                .thenReturn(history);

        subscriptionService.updateStatus(42L, 5L, SubscriptionStatus.PAUSED);

        verify(statusChangeRepository).delete(oldestChange);
        verify(statusChangeRepository).save(any(SubscriptionStatusChange.class));
    }

    private User createUser() {
        User user = new User();
        user.setId(42L);
        user.setEmail("sample@gmail.com");
        return user;
    }

    private Subscription createSubscription() {
        Subscription subscription = new Subscription();
        subscription.setId(5L);
        subscription.setUser(createUser());
        subscription.setCategory(new Category(1L, "Personal", "#123456", subscription.getUser()));
        subscription.setName("Streaming");
        subscription.setPrice(new BigDecimal("12.50"));
        subscription.setCurrency("EUR");
        subscription.setBillingCycle(BillingCycle.MONTHLY);
        subscription.setStartDate(LocalDate.now());
        subscription.setNextBillingDate(LocalDate.now().plusMonths(1));
        subscription.setStatus(SubscriptionStatus.ACTIVE);
        subscription.setPaymentMethod("Card");
        subscription.setNotes("Notes");
        return subscription;
    }
}
