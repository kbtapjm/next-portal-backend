package com.nextportal.api.dataset.dto;

import jakarta.validation.constraints.*;

public record DatasetVersionRequest(@NotNull @PositiveOrZero Long version) { }
