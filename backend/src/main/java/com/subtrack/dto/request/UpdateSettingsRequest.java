package com.subtrack.dto.request;

import com.subtrack.constant.DbConstants;
import com.subtrack.constant.MessageConstants;
import com.subtrack.constant.ValidationConstants;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateSettingsRequest(
        @NotBlank(message = MessageConstants.VALIDATION_CURRENCY_REQUIRED)
        @Size(min = DbConstants.CURRENCY_CODE_LENGTH, max = DbConstants.CURRENCY_CODE_LENGTH,
                message = MessageConstants.VALIDATION_CURRENCY_FORMAT)
        @Pattern(regexp = ValidationConstants.CURRENCY_REGEX,
                message = MessageConstants.VALIDATION_CURRENCY_FORMAT)
        String currency,
        boolean nightThemeEnabled,
        boolean emailReminderEnabled,
        @Min(value = ValidationConstants.REMINDER_DAYS_BEFORE_MIN,
                message = MessageConstants.VALIDATION_REMINDER_DAYS_RANGE)
        @Max(value = ValidationConstants.REMINDER_DAYS_BEFORE_MAX,
                message = MessageConstants.VALIDATION_REMINDER_DAYS_RANGE)
        int reminderDaysBefore
) {
}
