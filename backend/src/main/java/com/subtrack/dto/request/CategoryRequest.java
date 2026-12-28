package com.subtrack.dto.request;

import com.subtrack.constant.DbConstants;
import com.subtrack.constant.MessageConstants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank(message = MessageConstants.VALIDATION_NAME_REQUIRED)
        @Size(max = DbConstants.CATEGORY_NAME_MAX_LENGTH,
                message = MessageConstants.VALIDATION_CATEGORY_NAME_TOO_LONG)
        String name,

        @Pattern(regexp = "^#(?:[0-9a-fA-F]{3}){1,2}$",
                message = MessageConstants.VALIDATION_CATEGORY_COLOR_INVALID)
        @Size(max = DbConstants.COLOR_HEX_MAX_LENGTH,
                message = MessageConstants.VALIDATION_CATEGORY_COLOR_INVALID)
        String color
) {
}
