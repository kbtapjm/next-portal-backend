package com.nextportal.admin.menu.dto;

import com.nextportal.common.menu.entity.AdminMenu;

public record AdminMenuResponse(
    String code, String label, String parentCode, int displayOrder, boolean visible, long version, String screenCode
) {
    public static AdminMenuResponse from(AdminMenu menu) {
        return new AdminMenuResponse(
            menu.getCode(), menu.getLabel(), menu.getParentCode(),
            menu.getDisplayOrder(), menu.isVisible(), menu.getVersion(), menu.getScreenCode()
        );
    }
}
