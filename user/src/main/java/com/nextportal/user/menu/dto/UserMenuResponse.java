package com.nextportal.user.menu.dto;

import com.nextportal.common.menu.entity.AdminMenu;

public record UserMenuResponse(String code, String label, String parentCode, String screenCode) {
    public static UserMenuResponse from(AdminMenu menu) {
        return new UserMenuResponse(menu.getCode(), menu.getLabel(), menu.getParentCode(), menu.getScreenCode());
    }
}
