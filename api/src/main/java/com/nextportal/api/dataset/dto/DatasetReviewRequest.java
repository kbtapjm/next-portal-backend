package com.nextportal.api.dataset.dto;

import jakarta.validation.constraints.*;

public record DatasetReviewRequest(
    @NotNull Decision decision,
    @NotNull @Size(max = 1000) String reason,
    @NotNull @PositiveOrZero Long version
) {
    public enum Decision { APPROVE, REJECT }
}
