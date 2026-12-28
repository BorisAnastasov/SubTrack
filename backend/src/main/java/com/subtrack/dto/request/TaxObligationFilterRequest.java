package com.subtrack.dto.request;

import com.subtrack.constant.MessageConstants;
import com.subtrack.constant.ValidationConstants;
import com.subtrack.dto.enums.DirectionSortBy;
import com.subtrack.dto.enums.TaxObligationSortBy;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record TaxObligationFilterRequest(
        Long userId,

        @Size(max = ValidationConstants.SEARCH_TERM_MAX_LENGTH,
                message = MessageConstants.VALIDATION_SEARCH_TERM_MAX_LENGTH)
        String searchTerm,
        Boolean isPaid,
        LocalDate fromDate,
        LocalDate toDate,
        TaxObligationSortBy sortBy,
        DirectionSortBy directionSortBy
) {
    public TaxObligationFilterRequest(Long userId, int days) {
        this(userId, null, false, LocalDate.now(), LocalDate.now().plusDays(days),
                TaxObligationSortBy.DUE_DATE, DirectionSortBy.ASCENDING);
    }
}
