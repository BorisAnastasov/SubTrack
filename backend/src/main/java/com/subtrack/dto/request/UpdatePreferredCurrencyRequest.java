package com.subtrack.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UpdatePreferredCurrencyRequest(
        @NotBlank
        @Pattern(regexp = "[A-Z]{3}")
        String currency
) {  }
