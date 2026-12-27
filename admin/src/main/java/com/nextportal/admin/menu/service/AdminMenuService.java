package com.nextportal.admin.menu.service;

import com.nextportal.admin.menu.dto.*;
import com.nextportal.api.error.PortalException;
import com.nextportal.api.security.CurrentActor;
import com.nextportal.common.menu.entity.AdminMenu;
import com.nextportal.common.menu.entity.MenuPortal;
import com.nextportal.common.menu.repository.AdminMenuRepository;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@PreAuthorize("hasAuthority('menu:manage')")
public class AdminMenuService {
    private final AdminMenuRepository menus;

    @PreAuthorize("hasAuthority('admin:access')")
    public List<AdminNavigationResponse> navigation() {
        var visible = menus.findByPortalOrderByDisplayOrderAscCodeAsc(MenuPortal.ADMIN).stream()
            .filter(AdminMenu::isVisible).toList();
        return visible.stream()
            .filter(group -> group.getScreenCode() == null)
            .map(group -> new AdminNavigationResponse(group.getCode(), group.getLabel(), visible.stream()
                .filter(item -> group.getCode().equals(item.getParentCode()))
                .filter(item -> allowed(item.getScreenCode()))
                .map(item -> new AdminNavigationResponse.Item(item.getCode(), item.getLabel(), item.getScreenCode()))
                .toList()))
            .filter(group -> !group.children().isEmpty())
            .toList();
    }

    private boolean allowed(String screen) {
        return switch (screen) {
            case "datasets", "categories" -> CurrentActor.has("dataset:read")
                || CurrentActor.has("dataset:manage") || CurrentActor.has("dataset:review");
            case "members" -> CurrentActor.has("user:read") || CurrentActor.has("user:write");
            case "roles" -> CurrentActor.has("role:read") || CurrentActor.has("role:manage");
            default -> false;
        };
    }

    public List<AdminMenuResponse> settings(MenuPortal portal) {
        return menus.findByPortalOrderByDisplayOrderAscCodeAsc(portal).stream().map(AdminMenuResponse::from).toList();
    }

    @Transactional
    public AdminMenuResponse create(MenuPortal portal, AdminMenuCreateRequest request) {
        var current = menus.lockForUpdate(portal);
        if (menus.existsById(request.code())) {
            throw new PortalException(HttpStatus.CONFLICT, "이미 등록된 메뉴 코드입니다.");
        }
        validateTarget(portal, groups(current), request.screenCode(), request.parentCode());
        var siblings = current.stream().filter(menu -> Objects.equals(menu.getParentCode(), request.parentCode()))
            .sorted(Comparator.comparingInt(AdminMenu::getDisplayOrder)).toList();
        if (request.displayOrder() > siblings.size() + 1 || siblings.size() >= 999) {
            throw new PortalException(HttpStatus.BAD_REQUEST, "표시 순서를 확인해주세요.");
        }
        for (int index = 0; index < siblings.size(); index++) {
            var menu = siblings.get(index);
            int order = index + 1 < request.displayOrder() ? index + 1 : index + 2;
            menu.update(menu.getScreenCode(), menu.getLabel(), menu.getParentCode(), order, menu.isVisible());
        }
        var created = new AdminMenu(portal, request.code(), request.screenCode(), request.label(),
            request.parentCode(), request.displayOrder(), request.visible());
        return AdminMenuResponse.from(menus.saveAndFlush(created));
    }

    @Transactional
    public List<AdminMenuResponse> update(MenuPortal portal, AdminMenuUpdateRequest request) {
        var current = menus.lockForUpdate(portal).stream()
            .collect(Collectors.toMap(AdminMenu::getCode, Function.identity()));
        var groups = groups(current.values());
        var submitted = new HashSet<String>();
        var orders = new HashMap<String, Set<Integer>>();
        if (request.items().size() != current.size()) {
            throw new PortalException(HttpStatus.BAD_REQUEST, "모든 메뉴를 한 번씩 보내주세요.");
        }
        for (var item : request.items()) {
            var menu = current.get(item.code());
            if (menu == null || !submitted.add(item.code())) {
                throw new PortalException(HttpStatus.BAD_REQUEST, "메뉴 코드가 잘못되었거나 중복되었습니다.");
            }
            if (menu.getVersion() != item.version()) {
                throw new PortalException(HttpStatus.CONFLICT, "다른 관리자가 변경했습니다. 새로고침 후 다시 수정해주세요.");
            }
            String screen = item.screenCode() == null ? menu.getScreenCode() : item.screenCode();
            if (groups.contains(item.code()) && screen != null) {
                throw new PortalException(HttpStatus.BAD_REQUEST, "상위 그룹에 화면을 연결할 수 없습니다.");
            }
            validateTarget(portal, groups, screen, item.parentCode());
            if (!orders.computeIfAbsent(item.parentCode(), key -> new HashSet<>()).add(item.displayOrder())) {
                throw new PortalException(HttpStatus.BAD_REQUEST, "같은 그룹에서 표시 순서가 중복되었습니다.");
            }
            menu.update(screen, item.label(), item.parentCode(), item.displayOrder(), item.visible());
        }
        menus.flush();
        return settings(portal);
    }

    private Set<String> groups(Collection<AdminMenu> current) {
        return current.stream().filter(menu -> menu.getScreenCode() == null)
            .map(AdminMenu::getCode).collect(Collectors.toSet());
    }

    private void validateTarget(MenuPortal portal, Set<String> groups, String screen, String parent) {
        if (screen == null && parent == null) return;
        if (screen == null || !portal.supports(screen)) {
            throw new PortalException(HttpStatus.BAD_REQUEST, "포탈에서 지원하는 화면을 선택해주세요.");
        }
        if (parent == null ? portal == MenuPortal.ADMIN : !groups.contains(parent)) {
            throw new PortalException(HttpStatus.BAD_REQUEST, "같은 포탈의 상위 그룹을 선택해주세요.");
        }
    }
}
