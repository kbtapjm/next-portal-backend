package com.nextportal.admin.menu.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public record AdminMenuUpdateRequest(@NotEmpty List<@NotNull @Valid Item> items) {
    @Schema(name = "AdminMenuUpdateItem")
    public record Item(
        @NotBlank @Size(max = 30) String code,
        @NotBlank @Size(max = 40) String label,
        @Size(max = 30) String parentCode,
        @NotNull @Min(1) @Max(999) Integer displayOrder,
        @NotNull Boolean visible,
        @NotNull @PositiveOrZero Long version,
        @Size(max = 30) String screenCode
    ) {}
}
