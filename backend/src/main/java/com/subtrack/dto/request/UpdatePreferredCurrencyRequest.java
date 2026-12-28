package com.subtrack.dto.request;

import com.subtrack.constant.DbConstants;
import com.subtrack.constant.MessageConstants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdatePreferredCurrencyRequest(
        @NotBlank(message = MessageConstants.VALIDATION_CURRENCY_REQUIRED)
        @Size(min = DbConstants.CURRENCY_CODE_LENGTH, max = DbConstants.CURRENCY_CODE_LENGTH,
                message = MessageConstants.VALIDATION_CURRENCY_FORMAT)
        @Pattern(regexp = "[A-Z]{3}", message = MessageConstants.VALIDATION_CURRENCY_FORMAT)
        String currency
) {  }
