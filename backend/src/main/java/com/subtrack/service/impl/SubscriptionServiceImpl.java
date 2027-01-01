package com.subtrack.service.impl;

import com.subtrack.constant.DbConstants;
import com.subtrack.constant.MessageConstants;
import com.subtrack.exception.validation.DateRangeInvalidException;
import com.subtrack.exception.validation.InvalidUpcomingDaysException;
import com.subtrack.dto.enums.DirectionSortBy;
import com.subtrack.dto.enums.SubscriptionSortBy;
import com.subtrack.dto.request.CreateSubscriptionRequest;
import com.subtrack.dto.request.SubscriptionFilterRequest;
import com.subtrack.dto.request.UpdateSubscriptionRequest;
import com.subtrack.dto.response.CategorySpendingResponse;
import com.subtrack.dto.response.CurrencyTotalResponse;
import com.subtrack.dto.response.SubscriptionResponse;
import com.subtrack.dto.response.SubscriptionStatusChangeResponse;
import com.subtrack.dto.response.SubscriptionSummaryResponse;
import com.subtrack.entity.Category;
import com.subtrack.entity.Subscription;
import com.subtrack.entity.SubscriptionStatusChange;
import com.subtrack.entity.User;
import com.subtrack.entity.enums.BillingCycle;
import com.subtrack.entity.enums.SubscriptionStatus;
import com.subtrack.exception.category.CategoryNotFoundException;
import com.subtrack.exception.sub.SubscriptionNotFoundException;
import com.subtrack.exception.user.UserNotFoundException;
import com.subtrack.repository.CategoryRepository;
import com.subtrack.repository.SubscriptionReminderRepository;
import com.subtrack.repository.SubscriptionRepository;
import com.subtrack.repository.SubscriptionStatusChangeRepository;
import com.subtrack.repository.UserRepository;
import com.subtrack.service.ExchangeRateService;
import com.subtrack.service.SubscriptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional
public class SubscriptionServiceImpl implements SubscriptionService {

    public static final int WEEK_DAYS = 7;
    public static final int MONTH_DAYS = 30;
    public static final int THREE_MONTHS_DAYS = 90;
    public static final int WEEKS_IN_YEAR = 52;
    public static final int MONTHS_IN_YEAR = 12;
    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionReminderRepository reminderRepository;
    private final SubscriptionStatusChangeRepository statusChangeRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final ExchangeRateService exchangeRateService;

    @Override
    @Transactional(readOnly = true)
    public List<SubscriptionResponse> searchSubscriptions(SubscriptionFilterRequest request) {
        if (request.fromDate() != null && request.toDate() != null && request.fromDate().isAfter(request.toDate())) {
            throw new DateRangeInvalidException(MessageConstants.ERROR_DATE_RANGE_INVALID);
        }

        Comparator<Subscription> comparator = subscriptionComparator(request.subscriptionSortBy(),
                request.directionSortBy());
        String normalizedSearchTerm = request.searchTerm() == null ? null : 
                request.searchTerm().trim().toLowerCase(Locale.ROOT);

        return subscriptionRepository.findByUserId(request.userId()).stream()
                .filter(item -> request.status() == null || item.getStatus() == request.status())
                .filter(item -> request.categoryId() == null
                        || (item.getCategory() != null && item.getCategory().getId().equals(request.categoryId())))
                .filter(item -> 
                        request.billingCycle() == null || item.getBillingCycle() == request.billingCycle())
                .filter(item -> 
                        request.fromDate() == null || !item.getNextBillingDate().isBefore(request.fromDate()))
                .filter(item -> 
                        request.toDate() == null || !item.getNextBillingDate().isAfter(request.toDate()))
                .filter(item -> matchesQuery(item, normalizedSearchTerm))
                .sorted(comparator)
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubscriptionResponse> getUpcomingSubscriptions(Long userId, int days) {
        if (days != WEEK_DAYS && days != MONTH_DAYS && days != THREE_MONTHS_DAYS) {
            throw new InvalidUpcomingDaysException(MessageConstants.ERROR_SUBSCRIPTION_UPCOMING_DAYS_INVALID);
        }
        SubscriptionFilterRequest request = new SubscriptionFilterRequest(userId, days);

        return searchSubscriptions(request);
    }

    @Override
    @Transactional(readOnly = true)
    public SubscriptionSummaryResponse getSummary(Long userId) {
        return getSummary(userId, null);
    }

    @Override
    @Transactional(readOnly = true)
    public SubscriptionSummaryResponse getSummary(Long userId, String displayCurrency) {
        String normalizedDisplayCurrency = displayCurrency == null || displayCurrency.isBlank()
                ? null : displayCurrency.trim().toUpperCase(Locale.ROOT);
        Map<String, BigDecimal> monthlyTotals = new LinkedHashMap<>();
        Map<String, BigDecimal> annualTotals = new LinkedHashMap<>();
        Map<CategoryCurrencyKey, BigDecimal> categoryTotals = new LinkedHashMap<>();
        Map<CategoryCurrencyKey, BigDecimal> categoryAnnualTotals = new LinkedHashMap<>();
        for (Subscription subscription : subscriptionRepository.findByUserIdAndStatus(
                userId, SubscriptionStatus.ACTIVE)) {
            addSummaryTotals(subscription, normalizedDisplayCurrency,
                    monthlyTotals, annualTotals, categoryTotals, categoryAnnualTotals);
        }
        return new SubscriptionSummaryResponse(
                normalizedDisplayCurrency,
                toCurrencyTotals(monthlyTotals),
                toCurrencyTotals(annualTotals),
                toCategorySpending(categoryTotals, categoryAnnualTotals));
    }

    @Override
    @Transactional(readOnly = true)
    public String exportSubscriptions(Long userId) {
        StringBuilder csv = new StringBuilder(
                "name,price,currency,billingCycle,startDate,nextBillingDate,paymentMethod,category,status,notes\n");
        for (Subscription item : subscriptionRepository.findByUserId(userId)) {
            csv.append(csvValue(item.getName())).append(',')
                    .append(csvValue(item.getPrice().toPlainString())).append(',')
                    .append(csvValue(item.getCurrency())).append(',')
                    .append(csvValue(item.getBillingCycle().name())).append(',')
                    .append(csvValue(item.getStartDate() == null ? null : item.getStartDate().toString())).append(',')
                    .append(csvValue(item.getNextBillingDate().toString())).append(',')
                    .append(csvValue(item.getPaymentMethod())).append(',')
                    .append(csvValue(item.getCategory() == null ? null : item.getCategory().getName())).append(',')
                    .append(csvValue(item.getStatus().name())).append(',')
                    .append(csvValue(item.getNotes())).append('\n');
        }
        return csv.toString();
    }

    @Override
    public SubscriptionResponse createSubscription(Long userId, CreateSubscriptionRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(
                        MessageConstants.ERROR_USER_NOT_FOUND + userId));

        Subscription subscription = new Subscription();
        subscription.setUser(user);
        subscription.setStatus(SubscriptionStatus.ACTIVE);
        apply(subscription, request.categoryId(), request.name(), request.price(), request.currency(),
                request.billingCycle(), request.startDate(), request.nextBillingDate(),
                request.paymentMethod(), request.notes());
        subscription = subscriptionRepository.save(subscription);
        recordStatusChange(subscription, null, SubscriptionStatus.ACTIVE);
        return toResponse(subscription);
    }

    @Override
    public SubscriptionResponse editSubscription(
            Long userId, Long subscriptionId, UpdateSubscriptionRequest request) {
        Subscription subscription = getOwnedSubscription(userId, subscriptionId);
        applyUpdate(subscription, userId, request);
        return toResponse(subscriptionRepository.save(subscription));
    }

    @Override
    public void deleteSubscription(Long userId, Long subscriptionId) {
        Subscription subscription = getOwnedSubscription(userId, subscriptionId);
        reminderRepository.deleteAllBySubscriptionId(subscriptionId);
        statusChangeRepository.deleteAllBySubscriptionId(subscriptionId);
        subscriptionRepository.delete(subscription);
    }

    @Override
    public SubscriptionResponse updateStatus(Long userId, Long subscriptionId, SubscriptionStatus status) {
        Subscription subscription = getOwnedSubscription(userId, subscriptionId);
        if (subscription.getStatus() != status) {
            SubscriptionStatus previousStatus = subscription.getStatus();
            subscription.setStatus(status);
            subscriptionRepository.save(subscription);
            recordStatusChange(subscription, previousStatus, status);
        }
        return toResponse(subscription);
    }

    private void apply(
            Subscription subscription,
            Long categoryId,
            String name,
            BigDecimal price,
            String currency,
            BillingCycle billingCycle,
            LocalDate startDate,
            LocalDate nextBillingDate,
            String paymentMethod,
            String notes) {
        subscription.setCategory(categoryId == null ? null : getCategory(subscription.getUser().getId(), categoryId));
        subscription.setName(name);
        subscription.setPrice(price);
        subscription.setCurrency(currency);
        subscription.setBillingCycle(billingCycle);
        subscription.setStartDate(startDate);
        subscription.setNextBillingDate(nextBillingDate);
        subscription.setPaymentMethod(paymentMethod);
        subscription.setNotes(notes);
    }

    private void applyUpdate(
            Subscription subscription, Long userId, UpdateSubscriptionRequest request) {
        subscription.setCategory(
                request.categoryId() == null ? null : getCategory(userId, request.categoryId()));
        applyDetails(subscription, request);
        applyStatusChange(subscription, request.status());
    }

    private void applyDetails(
            Subscription subscription, UpdateSubscriptionRequest request) {
        if (request.name() != null) {
            subscription.setName(request.name());
        }
        if (request.price() != null) {
            subscription.setPrice(request.price());
        }
        if (request.currency() != null) {
            subscription.setCurrency(request.currency());
        }
        if (request.billingCycle() != null) {
            subscription.setBillingCycle(request.billingCycle());
        }
        if (request.startDate() != null) {
            subscription.setStartDate(request.startDate());
        }
        if (request.nextBillingDate() != null) {
            subscription.setNextBillingDate(request.nextBillingDate());
        }
        if (request.paymentMethod() != null) {
            subscription.setPaymentMethod(blankToNull(request.paymentMethod()));
        }
        if (request.notes() != null) {
            subscription.setNotes(blankToNull(request.notes()));
        }
    }

    private void applyStatusChange(
            Subscription subscription, SubscriptionStatus status) {
        if (status != null && subscription.getStatus() != status) {
            SubscriptionStatus previousStatus = subscription.getStatus();
            subscription.setStatus(status);
            recordStatusChange(subscription, previousStatus, status);
        }
    }

    private String blankToNull(String value) {
        return value.isBlank() ? null : value;
    }

    private Category getCategory(Long userId, Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new CategoryNotFoundException(
                        MessageConstants.ERROR_CATEGORY_NOT_FOUND + categoryId));
        if (category.getUser() != null && !category.getUser().getId().equals(userId)) {
            throw new CategoryNotFoundException(MessageConstants.ERROR_CATEGORY_NOT_FOUND + categoryId);
        }
        return category;
    }

    private Subscription getOwnedSubscription(Long userId, Long subscriptionId) {
        return subscriptionRepository.findByIdAndUserId(subscriptionId, userId)
                .orElseThrow(() -> new SubscriptionNotFoundException(
                        MessageConstants.ERROR_SUBSCRIPTION_NOT_FOUND + subscriptionId));
    }

    private void recordStatusChange(
            Subscription subscription, SubscriptionStatus previousStatus, SubscriptionStatus nextStatus) {
        SubscriptionStatusChange change = new SubscriptionStatusChange();
        change.setSubscription(subscription);
        change.setFromStatus(previousStatus);
        change.setToStatus(nextStatus);
        List<SubscriptionStatusChange> changes =
                statusChangeRepository.findBySubscriptionIdOrderByChangedAtDesc(subscription.getId());
        while (changes.size() >= DbConstants.STATUS_CHANGES_MAX_COUNT) {
            statusChangeRepository.delete(changes.removeLast());
        }
        statusChangeRepository.save(change);
    }

    private SubscriptionResponse toResponse(Subscription subscription) {
        Category category = subscription.getCategory();
        List<SubscriptionStatusChangeResponse> history =
                statusChangeRepository.findBySubscriptionIdOrderByChangedAtDesc(subscription.getId()).stream()
                        .map(change -> new SubscriptionStatusChangeResponse(
                                change.getFromStatus(), change.getToStatus(), change.getChangedAt()))
                        .toList();

        return new SubscriptionResponse(
                subscription.getId(),
                category == null ? null : category.getId(),
                category == null ? null : category.getName(),
                category == null ? null : category.getColor(),
                subscription.getName(),
                subscription.getPrice(),
                subscription.getCurrency(),
                subscription.getBillingCycle(),
                subscription.getStartDate(),
                subscription.getNextBillingDate(),
                subscription.getPaymentMethod(),
                subscription.getStatus(),
                subscription.getNotes(),
                history
        );
    }

    private Comparator<Subscription> subscriptionComparator(SubscriptionSortBy subscriptionSortBy,
                                                            DirectionSortBy directionSortBy) {
        subscriptionSortBy = (subscriptionSortBy == null) ? SubscriptionSortBy.NEXT_DATE : subscriptionSortBy;
        Comparator<Subscription> comparator = switch (subscriptionSortBy) {
            case NAME -> Comparator.comparing(Subscription::getName, String.CASE_INSENSITIVE_ORDER);
            case PRICE -> Comparator.comparing(Subscription::getPrice);
            case STATUS -> Comparator.comparing(Subscription::getStatus);
            case CATEGORY -> Comparator.comparing(
                    item -> item.getCategory() == null ? null : item.getCategory().getName(),
                    Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
            case BILLING_CYCLE -> Comparator.comparing(Subscription::getBillingCycle);
            case NEXT_DATE -> Comparator.comparing(Subscription::getNextBillingDate);
        };
        directionSortBy = (directionSortBy == null) ? DirectionSortBy.ASCENDING : directionSortBy;
        if (directionSortBy == DirectionSortBy.DESCENDING) {
            return comparator.reversed();
        }
        return comparator;
    }

    private boolean matchesQuery(Subscription subscription, String searchWord) {
        if (searchWord == null || searchWord.isBlank()) {
            return true;
        }
        Category category = subscription.getCategory();
        return contains(subscription.getName(), searchWord)
                || contains(subscription.getPaymentMethod(), searchWord)
                || contains(subscription.getNotes(), searchWord)
                || (category != null && contains(category.getName(), searchWord));
    }

    private boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private BigDecimal monthlyAmount(Subscription subscription) {
        BigDecimal price = subscription.getPrice();
        return switch (subscription.getBillingCycle()) {
            case WEEKLY -> price.multiply(BigDecimal.valueOf(WEEKS_IN_YEAR))
                    .divide(BigDecimal.valueOf(MONTHS_IN_YEAR), 2, RoundingMode.HALF_UP);
            case MONTHLY -> price;
            case YEARLY -> price.divide(BigDecimal.valueOf(MONTHS_IN_YEAR), 2, RoundingMode.HALF_UP);
        };
    }

    private BigDecimal annualAmount(Subscription subscription) {
        return switch (subscription.getBillingCycle()) {
            case WEEKLY -> subscription.getPrice().multiply(BigDecimal.valueOf(WEEKS_IN_YEAR));
            case MONTHLY -> subscription.getPrice().multiply(BigDecimal.valueOf(MONTHS_IN_YEAR));
            case YEARLY -> subscription.getPrice();
        };
    }

    private void addSummaryTotals(
            Subscription subscription,
            String displayCurrency,
            Map<String, BigDecimal> monthlyTotals,
            Map<String, BigDecimal> annualTotals,
            Map<CategoryCurrencyKey, BigDecimal> categoryTotals,
            Map<CategoryCurrencyKey, BigDecimal> categoryAnnualTotals) {
        BigDecimal monthlyAmount = monthlyAmount(subscription);
        BigDecimal annualAmount = annualAmount(subscription);
        String currency = subscription.getCurrency();
        if (displayCurrency != null) {
            monthlyAmount = exchangeRateService.convert(
                    monthlyAmount, currency, displayCurrency).convertedAmount();
            annualAmount = exchangeRateService.convert(
                    annualAmount, currency, displayCurrency).convertedAmount();
            currency = displayCurrency;
        }
        monthlyTotals.merge(currency, monthlyAmount, BigDecimal::add);
        annualTotals.merge(currency, annualAmount, BigDecimal::add);

        Category category = subscription.getCategory();
        CategoryCurrencyKey key = new CategoryCurrencyKey(
                category == null ? null : category.getId(),
                category == null ? "Uncategorized" : category.getName(),
                category == null ? null : category.getColor(),
                currency);
        categoryTotals.merge(key, monthlyAmount, BigDecimal::add);
        categoryAnnualTotals.merge(key, annualAmount, BigDecimal::add);
    }

    private List<CategorySpendingResponse> toCategorySpending(
            Map<CategoryCurrencyKey, BigDecimal> totals,
            Map<CategoryCurrencyKey, BigDecimal> annualTotals) {
        return totals.entrySet().stream()
                .map(entry -> new CategorySpendingResponse(
                        entry.getKey().categoryId(),
                        entry.getKey().categoryName(),
                        entry.getKey().categoryColor(),
                        entry.getKey().currency(),
                        entry.getValue(),
                        annualTotals.get(entry.getKey())))
                .toList();
    }

    private List<CurrencyTotalResponse> toCurrencyTotals(Map<String, BigDecimal> totals) {
        return totals.entrySet().stream()
                .map(entry -> new CurrencyTotalResponse(entry.getKey(), entry.getValue()))
                .toList();
    }

    private String csvValue(String value) {
        if (value == null) {
            return "";
        }
        if (!value.isEmpty() && "=+-@".indexOf(value.charAt(0)) >= 0) {
            value = "'" + value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private record CategoryCurrencyKey(Long categoryId, String categoryName, String categoryColor, String currency) {
    }
}
