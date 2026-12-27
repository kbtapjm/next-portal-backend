package com.nextportal.api.dataset.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public record DatasetSaveRequest(
    @NotBlank @Size(max = 200) String title,
    @NotBlank @Size(max = 4000) String description,
    @NotBlank @Size(max = 200) String provider,
    @NotBlank @Size(max = 2000) String sourceUrl,
    @NotBlank @Size(max = 100) String category,
    @NotNull @Size(max = 200) String updateFrequency,
    LocalDate referenceDate,
    @NotNull @Size(max = 2000) String terms,
    @NotNull @Size(max = 20) List<@NotBlank @Size(max = 50) String> tags,
    @NotEmpty @Size(max = 200) List<@NotNull @Valid DatasetColumnRequest> columns,
    boolean publish,
    @PositiveOrZero Long version
) { }
