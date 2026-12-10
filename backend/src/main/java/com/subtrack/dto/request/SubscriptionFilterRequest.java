package com.subtrack.dto.request;

import com.subtrack.constant.MessageConstants;
import com.subtrack.dto.enums.SortBy;
import com.subtrack.dto.enums.SortDirection;
import com.subtrack.entity.enums.BillingCycle;
import com.subtrack.entity.enums.SubscriptionStatus;
import jakarta.validation.constraints.Size;
import com.subtrack.constant.ValidationConstants;

import java.time.LocalDate;

public record FilterSubscriptionsRequest(Long userId,

                                         @Size(max = ValidationConstants.SEARCHED_WORD_MAX_LENGTH,
                                                 message = MessageConstants.VALIDATION_SEARCHED_WORD_MAX_LENGTH)
                                         String searchedWord,
                                         SubscriptionStatus status,
                                         Long categoryId,
                                         BillingCycle billingCycle,
                                         LocalDate fromDate,
                                         LocalDate toDate,
                                         SortBy sortBy,
                                         SortDirection sortDirection) {
}
