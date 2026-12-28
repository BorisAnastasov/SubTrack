package com.subtrack.dto.request;

import com.subtrack.constant.MessageConstants;
import com.subtrack.dto.enums.SubscriptionSortBy;
import com.subtrack.dto.enums.DirectionSortBy;
import com.subtrack.entity.enums.BillingCycle;
import com.subtrack.entity.enums.SubscriptionStatus;
import jakarta.validation.constraints.Size;
import com.subtrack.constant.ValidationConstants;

import java.time.LocalDate;


public record SubscriptionFilterRequest(
        Long userId,

        @Size(max = ValidationConstants.SEARCH_TERM_MAX_LENGTH,
                message = MessageConstants.VALIDATION_SEARCH_TERM_MAX_LENGTH)
        String searchTerm,
        SubscriptionStatus status,
        Long categoryId,
        BillingCycle billingCycle,
        LocalDate fromDate,
        LocalDate toDate,
        SubscriptionSortBy subscriptionSortBy,
        DirectionSortBy directionSortBy) {

        public SubscriptionFilterRequest(Long userId, int days) {
                this(userId, null, null, null, null,
                        LocalDate.now(), LocalDate.now().plusDays(days), null, null);
        }
}
