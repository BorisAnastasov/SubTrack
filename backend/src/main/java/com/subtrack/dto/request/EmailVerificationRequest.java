package com.subtrack.dto.request;

import com.subtrack.constant.MessageConstants;
import com.subtrack.constant.ValidationConstants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EmailVerificationRequest(
        @NotBlank(message = MessageConstants.VALIDATION_VERIFICATION_TOKEN_REQUIRED)
        @Size(min = ValidationConstants.SAFE_TOKEN_LENGTH, max = ValidationConstants.SAFE_TOKEN_LENGTH,
                message = MessageConstants.VALIDATION_TOKEN_LENGTH)
        String token
) {
}
