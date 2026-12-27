package com.nextportal.user.menu.service;

import com.nextportal.api.security.CurrentActor;
import com.nextportal.common.menu.entity.AdminMenu;
import com.nextportal.common.menu.entity.MenuPortal;
import com.nextportal.common.menu.repository.AdminMenuRepository;
import com.nextportal.user.menu.dto.UserMenuResponse;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserMenuService {
    private final AdminMenuRepository menus;

    @PreAuthorize("hasAuthority('portal:access')")
    public List<UserMenuResponse> navigation() {
        var visible = menus.findByPortalOrderByDisplayOrderAscCodeAsc(MenuPortal.USER).stream()
            .filter(AdminMenu::isVisible).toList();
        var groups = visible.stream().filter(menu -> menu.getScreenCode() == null)
            .map(AdminMenu::getCode).collect(Collectors.toSet());
        var pages = visible.stream().filter(menu -> menu.getScreenCode() != null)
            .filter(menu -> menu.getParentCode() == null || groups.contains(menu.getParentCode()))
            .filter(menu -> allowed(menu.getScreenCode())).toList();
        var populated = pages.stream().map(AdminMenu::getParentCode).collect(Collectors.toSet());
        return visible.stream().filter(menu -> populated.contains(menu.getCode()) || pages.contains(menu))
            .map(UserMenuResponse::from).toList();
    }

    private boolean allowed(String screen) {
        return switch (screen) {
            case "catalog", "mine" -> CurrentActor.has("dataset:read") || CurrentActor.has("dataset:submit");
            case "favorites" -> CurrentActor.has("dataset:read");
            case "account" -> true;
            default -> false;
        };
    }
}
