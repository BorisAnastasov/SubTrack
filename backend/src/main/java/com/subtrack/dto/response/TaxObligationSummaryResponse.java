package com.subtrack.dto.response;

import java.math.BigDecimal;

public record TaxObligationSummaryResponse(
        int totalCount,
        int paidCount,
        int unpaidCount,
        int overdueCount,
        int dueInNext30DaysCount,
        BigDecimal totalAmount,
        BigDecimal paidAmount,
        BigDecimal unpaidAmount,
        BigDecimal overdueAmount,
        BigDecimal dueInNext30DaysAmount
) {
}
