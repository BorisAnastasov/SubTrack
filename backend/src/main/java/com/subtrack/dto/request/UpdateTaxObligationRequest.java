package com.subtrack.dto.request;

import com.subtrack.constant.DbConstants;
import com.subtrack.constant.MessageConstants;
import com.subtrack.constant.ValidationConstants;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record UpdateTaxObligationRequest(
        @Size(max = DbConstants.TAX_TITLE_MAX_LENGTH, message = MessageConstants.VALIDATION_TAX_TITLE_TOO_LONG)
        @Pattern(regexp = ".*\\S.*", message = MessageConstants.VALIDATION_NAME_REQUIRED)
        String title,

        @DecimalMin(
                value = ValidationConstants.MIN_SUBSCRIPTION_PRICE,
                message = MessageConstants.VALIDATION_PRICE_POSITIVE)
        @Digits(integer = DbConstants.DECIMAL_PRECISION - DbConstants.DECIMAL_SCALE,
                fraction = DbConstants.DECIMAL_SCALE, message = MessageConstants.VALIDATION_DECIMAL_FORMAT)
        BigDecimal amount,

        LocalDate dueDate,

        @Min(value = ValidationConstants.REMINDER_DAYS_BEFORE_MIN,
                message = MessageConstants.VALIDATION_REMINDER_DAYS_RANGE)
        @Max(value = ValidationConstants.REMINDER_DAYS_BEFORE_MAX,
                message = MessageConstants.VALIDATION_REMINDER_DAYS_RANGE)
        Integer reminderDaysBefore,

        Boolean isPaid
) {
}
