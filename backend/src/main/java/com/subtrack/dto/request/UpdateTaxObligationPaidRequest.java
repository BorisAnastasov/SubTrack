package com.subtrack.dto.request;

import jakarta.validation.constraints.NotNull;

public record UpdateTaxObligationPaidRequest(@NotNull Boolean isPaid) {
}
