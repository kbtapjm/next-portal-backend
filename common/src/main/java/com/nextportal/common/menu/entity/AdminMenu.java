package com.nextportal.common.menu.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "portal_admin_menu")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AdminMenu {
    @Id
    @Column(length = 30)
    private String code;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private MenuPortal portal;
    @Column(length = 30)
    private String screenCode;
    @Column(nullable = false, length = 40)
    private String label;
    @Column(name = "parent_code", length = 30)
    private String parentCode;
    @Column(nullable = false)
    private int displayOrder;
    @Column(nullable = false)
    private boolean visible;
    @Version
    private long version;

    public AdminMenu(MenuPortal portal, String code, String screenCode, String label,
                     String parentCode, int displayOrder, boolean visible) {
        this.portal = portal;
        this.code = code;
        update(screenCode, label, parentCode, displayOrder, visible);
    }

    public void update(String screenCode, String label, String parentCode, int displayOrder, boolean visible) {
        this.screenCode = screenCode;
        this.label = label.strip();
        this.parentCode = parentCode;
        this.displayOrder = displayOrder;
        this.visible = visible;
    }
}
