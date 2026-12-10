package com.subtrack.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TaxObligationResponse(
        Long id,
        String title,
        BigDecimal amount,
        LocalDate dueDate,
        boolean isPaid,
        Integer reminderDaysBefore
) {
}
