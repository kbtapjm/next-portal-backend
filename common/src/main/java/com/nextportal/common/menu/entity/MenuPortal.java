package com.nextportal.common.menu.entity;

import java.util.Set;

public enum MenuPortal {
    ADMIN(Set.of("datasets", "categories", "members", "roles")),
    USER(Set.of("catalog", "mine", "favorites", "account"));

    private final Set<String> screens;

    MenuPortal(Set<String> screens) {
        this.screens = screens;
    }

    public boolean supports(String screenCode) {
        return screens.contains(screenCode);
    }
}
