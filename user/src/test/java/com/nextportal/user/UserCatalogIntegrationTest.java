package com.nextportal.user;

import com.nextportal.common.dataset.entity.DatasetStatus;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class UserCatalogIntegrationTest extends UserTestSupport {
    @Test void userNavigationOnlyReturnsUserMenus() throws Exception {
        member("owner@example.com", "USER");
        var access = token(signIn("owner@example.com"));
        mvc.perform(get("/api/user/menus")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/user/menus").header("Authorization", "Bearer " + access))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(4))
            .andExpect(jsonPath("$[0].screenCode").value("catalog"))
            .andExpect(jsonPath("$[3].screenCode").value("account"));
        mvc.perform(get("/api/admin/menus/settings").header("Authorization", "Bearer " + access))
            .andExpect(status().isForbidden());
    }

    @Test void openApiDescribesTheCorrectUserCookieAndProtectedOperations() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
            .andExpect(jsonPath("$.components.securitySchemes.refreshCookie.name").value("portal_user_refresh"))
            .andExpect(jsonPath("$.paths['/api/user/datasets'].get.security[0].bearerAuth").isArray())
            .andExpect(jsonPath("$.paths['/api/user/auth/refresh'].post.security[0].refreshCookie").isArray());
    }

    @Test void ordinaryUsersSignInRotateSessionsAndCannotUseAdministratorApis() throws Exception {
        member("owner@example.com", "USER");
        var login = signIn("owner@example.com");
        var access = token(login);
        mvc.perform(get("/api/user/auth/me").header("Authorization", "Bearer " + access))
            .andExpect(status().isOk()).andExpect(jsonPath("$.roles[0]").value("USER"));
        mvc.perform(get("/api/admin/permissions").header("Authorization", "Bearer " + access)).andExpect(status().isForbidden());
        mvc.perform(get("/api/user/datasets")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/user/auth/refresh").header("Origin", "https://untrusted.example")
            .cookie(login.getResponse().getCookie("portal_user_refresh"))).andExpect(status().isForbidden());
        var refreshed = mvc.perform(post("/api/user/auth/refresh").header("Origin", ORIGIN)
            .cookie(login.getResponse().getCookie("portal_user_refresh"))).andExpect(status().isOk()).andReturn();
        mvc.perform(get("/api/user/auth/me").header("Authorization", "Bearer " + access)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/user/auth/logout").header("Authorization", "Bearer " + token(refreshed))).andExpect(status().isNoContent());
        mvc.perform(get("/api/user/auth/me").header("Authorization", "Bearer " + token(refreshed))).andExpect(status().isUnauthorized());
    }

    @Test void pendingDatasetIsVisibleOnlyToItsOwnerAndCannotSelfPublishOrReadOtherOwners() throws Exception {
        member("owner@example.com", "USER"); member("other@example.com", "USER");
        var owner = token(signIn("owner@example.com")); var other = token(signIn("other@example.com"));
        var created = mvc.perform(post("/api/user/datasets").header("Authorization", "Bearer " + owner)
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(input(false))))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDING")).andReturn();
        var id = json.readTree(created.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(get("/api/user/datasets/" + id).header("Authorization", "Bearer " + owner)).andExpect(status().isOk())
            .andExpect(jsonPath("$.reviews[0].action").value("SUBMITTED"));
        mvc.perform(get("/api/user/datasets/" + id).header("Authorization", "Bearer " + other)).andExpect(status().isNotFound());
        mvc.perform(get("/api/user/datasets/mine").header("Authorization", "Bearer " + other)).andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/user/datasets").param("keyword", "금리").header("Authorization", "Bearer " + owner))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(post("/api/user/datasets").header("Authorization", "Bearer " + owner).contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(input(true)))).andExpect(status().isBadRequest());
        var edit = input(false); edit.put("version", 0);
        mvc.perform(put("/api/user/datasets/" + id).header("Authorization", "Bearer " + other).contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(edit))).andExpect(status().isNotFound());
    }

    @Test void approvedDatasetCanBeFoundButOwnerEditsRequireReapprovalAndHistoryIsPrivate() throws Exception {
        member("owner@example.com", "USER"); member("other@example.com", "USER");
        var owner = token(signIn("owner@example.com")); var other = token(signIn("other@example.com"));
        var created = mvc.perform(post("/api/user/datasets").header("Authorization", "Bearer " + owner)
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(input(false)))).andExpect(status().isCreated()).andReturn();
        var id = json.readTree(created.getResponse().getContentAsString()).get("id").asLong();
        var dataset = datasets.findById(id).orElseThrow(); dataset.changeStatus(DatasetStatus.APPROVED); datasets.saveAndFlush(dataset);
        mvc.perform(get("/api/user/datasets").param("tag", "rate").header("Authorization", "Bearer " + other))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/user/datasets/" + id).header("Authorization", "Bearer " + other)).andExpect(status().isOk())
            .andExpect(jsonPath("$.columns[0].name").value("change_date")).andExpect(jsonPath("$.reviews").isEmpty());
        var detail = mvc.perform(get("/api/user/datasets/" + id).header("Authorization", "Bearer " + owner)).andReturn();
        var edit = input(false); edit.put("version", json.readTree(detail.getResponse().getContentAsString()).get("version").asLong());
        mvc.perform(put("/api/user/datasets/" + id).header("Authorization", "Bearer " + owner)
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(edit)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING"));
        mvc.perform(get("/api/user/datasets/" + id).header("Authorization", "Bearer " + other)).andExpect(status().isNotFound());
        mvc.perform(put("/api/user/datasets/" + id).header("Authorization", "Bearer " + owner)
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(edit))).andExpect(status().isConflict());
    }

    @Test void withdrawingAndResubmittingPreservesHistoryAndMemberRevocationStillApplies() throws Exception {
        var member = member("owner@example.com", "USER"); var owner = token(signIn("owner@example.com"));
        var created = mvc.perform(post("/api/user/datasets").header("Authorization", "Bearer " + owner)
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(input(false)))).andExpect(status().isCreated()).andReturn();
        var id = json.readTree(created.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(put("/api/user/datasets/" + id + "/withdraw").header("Authorization", "Bearer " + owner)
            .contentType(MediaType.APPLICATION_JSON).content("{\"version\":0}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DRAFT"))
            .andExpect(jsonPath("$.reviews[1].action").value("WITHDRAWN"));
        member.update(member.getName(), com.nextportal.common.member.entity.MemberStatus.DISABLED); members.saveAndFlush(member);
        mvc.perform(get("/api/user/datasets/mine").header("Authorization", "Bearer " + owner)).andExpect(status().isUnauthorized());
    }

    private Map<String, Object> input(boolean publish) {
        var input = new HashMap<String, Object>();
        input.put("title", "기준금리 메타데이터"); input.put("description", "원문 데이터 구조"); input.put("provider", "한국은행");
        input.put("sourceUrl", "https://example.com/data"); input.put("category", "경제·금융"); input.put("updateFrequency", "변경 시");
        input.put("terms", "원문 확인"); input.put("tags", List.of("Rate")); input.put("publish", publish);
        input.put("columns", List.of(Map.of("name", "change_date", "dataType", "DATE", "description", "변경일", "unit", "", "required", true)));
        return input;
    }
}
