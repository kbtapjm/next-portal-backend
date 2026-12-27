package com.nextportal.api.dataset.dto;

import jakarta.validation.constraints.*;

public record DatasetColumnRequest(
    @NotBlank @Size(max = 100) String name,
    @NotBlank @Size(max = 80) String dataType,
    @NotNull @Size(max = 1000) String description,
    @NotNull @Size(max = 100) String unit,
    boolean required
) { }
