package com.subtrack.dto.request;

import jakarta.validation.constraints.NotNull;

public record UpdateNightThemeRequest(@NotNull Boolean nightThemeEnabled) {
}
