package com.nextportal.admin.menu.dto;

import jakarta.validation.constraints.*;

public record AdminMenuCreateRequest(
    @NotBlank @Pattern(regexp = "[a-z][a-z0-9_]{0,29}") String code,
    @NotBlank @Size(max = 40) String label,
    @Size(max = 30) String parentCode,
    @Size(max = 30) String screenCode,
    @NotNull @Min(1) @Max(999) Integer displayOrder,
    @NotNull Boolean visible
) {}
