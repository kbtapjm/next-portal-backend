package com.nextportal.admin;

import com.nextportal.admin.menu.dto.AdminMenuUpdateRequest;
import com.nextportal.admin.menu.dto.AdminMenuUpdateRequest.Item;
import com.nextportal.common.menu.repository.AdminMenuRepository;
import com.nextportal.common.menu.entity.MenuPortal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AdminMenuIntegrationTest extends AdminTestSupport {
    @Autowired AdminMenuRepository menus;

    @Test void viewerSeesOnlyAllowedItemsAndCannotChangeSettings() throws Exception {
        member("viewer@example.com", "USER_VIEWER");
        var viewer = "Bearer " + token(signIn("viewer@example.com"));
        mvc.perform(get("/api/admin/menus").header("Authorization", viewer))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].children.length()").value(1))
            .andExpect(jsonPath("$[0].children[0].code").value("members"));
        mvc.perform(get("/api/admin/menus/settings").header("Authorization", viewer))
            .andExpect(status().isForbidden());
        save(viewer, current()).andExpect(status().isForbidden());
    }

    @Test void changesApplyToNavigationAndStaleWritesAreRejected() throws Exception {
        var root = "Bearer " + token(signIn());
        var original = current();
        var updated = original.stream().map(item -> switch (item.code()) {
            case "data" -> new Item("data", "자료", null, 2, false, item.version(), item.screenCode());
            case "users" -> new Item("users", "운영", null, 1, true, item.version(), item.screenCode());
            case "categories" -> new Item("categories", "분류", "users", 3, true, item.version(), item.screenCode());
            case "roles" -> new Item("roles", item.label(), "users", 2, false, item.version(), item.screenCode());
            default -> item;
        }).toList();
        try {
            save(root, updated).andExpect(status().isOk());
            mvc.perform(get("/api/admin/menus").header("Authorization", root))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].label").value("운영"))
                .andExpect(jsonPath("$[0].children.length()").value(2))
                .andExpect(jsonPath("$[0].children[1].label").value("분류"));
            save(root, original).andExpect(status().isConflict());
            save(root, updated.subList(0, 1)).andExpect(status().isBadRequest());
        } finally {
            var versions = current();
            var restored = original.stream().map(item -> new Item(
                item.code(), item.label(), item.parentCode(), item.displayOrder(), item.visible(),
                versions.stream().filter(row -> row.code().equals(item.code())).findFirst().orElseThrow().version(), item.screenCode()
            )).toList();
            save(root, restored).andExpect(status().isOk());
        }
    }

    @Test void userMenusCanBeGroupedButCannotUseAdminScreensOrParents() throws Exception {
        var root = "Bearer " + token(signIn());
        var path = "/api/admin/menus/settings?portal=USER";
        var group = """
            {"code":"user_data","label":"데이터","displayOrder":1,"visible":true}
            """;
        mvc.perform(post(path).header("Authorization", root).contentType(MediaType.APPLICATION_JSON).content(group))
            .andExpect(status().isCreated());
        mvc.perform(post(path).header("Authorization", root).contentType(MediaType.APPLICATION_JSON).content(group))
            .andExpect(status().isConflict());
        var child = """
            {"code":"user_link","label":"탐색","screenCode":"catalog","parentCode":"user_data","displayOrder":1,"visible":true}
            """;
        mvc.perform(post(path).header("Authorization", root).contentType(MediaType.APPLICATION_JSON)
            .content(child.replace("user_data", "data"))).andExpect(status().isBadRequest());
        mvc.perform(post(path).header("Authorization", root).contentType(MediaType.APPLICATION_JSON)
            .content(child.replace("catalog", "roles"))).andExpect(status().isBadRequest());
        mvc.perform(post(path).header("Authorization", root).contentType(MediaType.APPLICATION_JSON).content(child))
            .andExpect(status().isCreated());
        mvc.perform(get(path).header("Authorization", root)).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].code").value("user_data"))
            .andExpect(jsonPath("$[1].parentCode").value("user_data"));
        mvc.perform(get("/api/admin/menus/settings").header("Authorization", root))
            .andExpect(jsonPath("$.length()").value(6));
    }

    private List<Item> current() {
        return menus.findByPortalOrderByDisplayOrderAscCodeAsc(MenuPortal.ADMIN).stream().map(menu -> new Item(menu.getCode(), menu.getLabel(), menu.getParentCode(),
            menu.getDisplayOrder(), menu.isVisible(), menu.getVersion(), menu.getScreenCode())).toList();
    }

    private ResultActions save(String authorization, List<Item> items) throws Exception {
        return mvc.perform(put("/api/admin/menus/settings").header("Authorization", authorization)
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(new AdminMenuUpdateRequest(items))));
    }
}
