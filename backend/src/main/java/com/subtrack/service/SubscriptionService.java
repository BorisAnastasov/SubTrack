package com.subtrack.service;

import com.subtrack.dto.request.CreateSubscriptionRequest;
import com.subtrack.dto.request.SubscriptionFilterRequest;
import com.subtrack.dto.request.UpdateSubscriptionRequest;
import com.subtrack.dto.response.SubscriptionSummaryResponse;
import com.subtrack.entity.enums.SubscriptionStatus;
import com.subtrack.dto.response.SubscriptionResponse;
import jakarta.validation.Valid;

import java.util.List;

public interface SubscriptionService {
    List<SubscriptionResponse> searchSubscriptions(SubscriptionFilterRequest request);

    List<SubscriptionResponse> getUpcomingSubscriptions(Long userId, int days);

    SubscriptionSummaryResponse getSummary(Long userId);

    SubscriptionSummaryResponse getSummary(Long userId, String displayCurrency);

    String exportSubscriptions(Long userId);

    SubscriptionResponse createSubscription(Long userId, @Valid CreateSubscriptionRequest subscriptionRequest);

    SubscriptionResponse editSubscription(
            Long userId, Long subscriptionId, @Valid UpdateSubscriptionRequest subscriptionRequest);

    void deleteSubscription(Long userId, Long subscriptionId);

    SubscriptionResponse updateStatus(Long userId, Long subscriptionId, SubscriptionStatus status);
}
