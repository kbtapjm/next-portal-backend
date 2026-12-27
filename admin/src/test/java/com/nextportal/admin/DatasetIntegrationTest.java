package com.nextportal.admin;

import com.nextportal.common.dataset.entity.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class DatasetIntegrationTest extends AdminTestSupport {
    @Test void administratorCreatesPrivateOrPublishedCatalogAndEditsWithVersion() throws Exception {
        var root = token(signIn());
        var created = mvc.perform(post("/api/admin/datasets").header("Authorization", "Bearer " + root)
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(input(true))))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("APPROVED"))
            .andExpect(jsonPath("$.columns[0].name").value("change_date"))
            .andExpect(jsonPath("$.tags[0]").value("rate"))
            .andExpect(jsonPath("$.reviews[0].action").value("PUBLISHED")).andReturn();
        var body = json.readTree(created.getResponse().getContentAsString());
        var id = body.get("id").asLong();
        var update = input(false); update.put("version", body.get("version").asLong());
        mvc.perform(put("/api/admin/datasets/" + id).header("Authorization", "Bearer " + root)
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(update)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DRAFT"))
            .andExpect(jsonPath("$.version").value(1));
        mvc.perform(put("/api/admin/datasets/" + id).header("Authorization", "Bearer " + root)
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(update))).andExpect(status().isConflict());
        mvc.perform(get("/api/admin/datasets").param("status", "APPROVED").header("Authorization", "Bearer " + root))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test void pendingReviewNeedsReasonAndCurrentVersionAndCannotBeRepeated() throws Exception {
        var owner = member("owner@example.com", "USER");
        var dataset = pending(owner.getId());
        var root = token(signIn());
        var path = "/api/admin/datasets/" + dataset.getId() + "/reviews";
        mvc.perform(post(path).header("Authorization", "Bearer " + root).contentType(MediaType.APPLICATION_JSON)
            .content("{\"decision\":\"REJECT\",\"reason\":\" \",\"version\":0}")).andExpect(status().isBadRequest());
        mvc.perform(post(path).header("Authorization", "Bearer " + root).contentType(MediaType.APPLICATION_JSON)
            .content("{\"decision\":\"REJECT\",\"reason\":\"출처 보완 필요\",\"version\":0}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REJECTED"))
            .andExpect(jsonPath("$.reviews[0].reason").value("출처 보완 필요"));
        mvc.perform(post(path).header("Authorization", "Bearer " + root).contentType(MediaType.APPLICATION_JSON)
            .content("{\"decision\":\"APPROVE\",\"reason\":\"\",\"version\":1}")).andExpect(status().isConflict());
        var second = pending(owner.getId());
        mvc.perform(post("/api/admin/datasets/" + second.getId() + "/reviews").header("Authorization", "Bearer " + root)
            .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"APPROVE\",\"reason\":\"확인\",\"version\":0}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APPROVED"));
        assertThat(datasetReviews.findByDatasetIdOrderByIdAsc(second.getId())).hasSize(1);
    }

    @Test void datasetReadDoesNotGrantReviewOrManagementAndExistingViewerHasNoCatalogAccess() throws Exception {
        var root = token(signIn());
        mvc.perform(post("/api/admin/roles").header("Authorization", "Bearer " + root).contentType(MediaType.APPLICATION_JSON)
            .content("{\"code\":\"TEST_DATASET_READER\",\"name\":\"데이터 조회\",\"permissions\":[\"admin:access\",\"dataset:read\"]}"))
            .andExpect(status().isCreated());
        member("reader@example.com", "TEST_DATASET_READER");
        member("viewer@example.com", "USER_VIEWER");
        var reader = token(signIn("reader@example.com"));
        var dataset = pending(admin.getId());
        mvc.perform(get("/api/admin/datasets/" + dataset.getId()).header("Authorization", "Bearer " + reader)).andExpect(status().isOk());
        mvc.perform(post("/api/admin/datasets/" + dataset.getId() + "/reviews").header("Authorization", "Bearer " + reader)
            .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"APPROVE\",\"reason\":\"\",\"version\":0}"))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/datasets").header("Authorization", "Bearer " + reader).contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(input(true)))).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/datasets").header("Authorization", "Bearer " + token(signIn("viewer@example.com"))))
            .andExpect(status().isForbidden());
    }

    @Test void validatesMetadataAndTreatsSearchWildcardsLiterally() throws Exception {
        var root = token(signIn());
        var invalid = input(true); invalid.put("sourceUrl", "javascript:alert(1)");
        mvc.perform(post("/api/admin/datasets").header("Authorization", "Bearer " + root).contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(invalid))).andExpect(status().isBadRequest());
        invalid = input(true); invalid.put("columns", List.of(column(), column()));
        mvc.perform(post("/api/admin/datasets").header("Authorization", "Bearer " + root).contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(invalid))).andExpect(status().isBadRequest());
        var valid = input(true); valid.put("title", "100% rate");
        mvc.perform(post("/api/admin/datasets").header("Authorization", "Bearer " + root).contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(valid))).andExpect(status().isCreated());
        mvc.perform(post("/api/admin/datasets").header("Authorization", "Bearer " + root).contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(input(true)))).andExpect(status().isCreated());
        mvc.perform(get("/api/admin/datasets").param("keyword", "%").header("Authorization", "Bearer " + root))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/admin/datasets").param("tag", "RATE").param("category", "경제·금융")
            .param("size", "1").header("Authorization", "Bearer " + root))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2)).andExpect(jsonPath("$.totalPages").value(2));
        mvc.perform(get("/api/admin/datasets").param("size", "101").header("Authorization", "Bearer " + root)).andExpect(status().isBadRequest());
    }

    private Dataset pending(long owner) {
        var dataset = new Dataset(owner);
        dataset.update("검토 대상", "설명", "기관", "https://example.com/data", "경제·금융", "변경 시", null, "원문 확인",
            List.of("rate"), List.of(new DatasetColumn("change_date", "DATE", "변경일", "", true)), DatasetStatus.PENDING);
        return datasets.saveAndFlush(dataset);
    }

    private Map<String, Object> column() { return Map.of("name", "change_date", "dataType", "DATE", "description", "변경일", "unit", "", "required", true); }

    private Map<String, Object> input(boolean publish) {
        var input = new HashMap<String, Object>();
        input.put("title", "기준금리 메타데이터"); input.put("description", "원문 데이터 구조"); input.put("provider", "한국은행");
        input.put("sourceUrl", "https://example.com/data"); input.put("category", "경제·금융"); input.put("updateFrequency", "변경 시");
        input.put("terms", "원문 확인"); input.put("tags", List.of("Rate")); input.put("columns", List.of(column())); input.put("publish", publish);
        return input;
    }
}
