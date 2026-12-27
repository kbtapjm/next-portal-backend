package com.nextportal.admin.menu.dto;

import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

public record AdminNavigationResponse(String code, String label, List<Item> children) {
    @Schema(name = "AdminNavigationItem")
    public record Item(String code, String label, String screenCode) {}
}
