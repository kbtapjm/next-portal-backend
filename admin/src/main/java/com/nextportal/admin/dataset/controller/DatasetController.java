package com.nextportal.admin.dataset.controller;

import com.nextportal.api.dataset.dto.*;
import com.nextportal.api.dataset.service.DatasetService;
import com.nextportal.common.dataset.entity.DatasetStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@RequestMapping("/api/admin/datasets")
@Tag(name = "04. 데이터셋 관리", description = "메타데이터·스키마·분류 등록 및 승인·공개 관리")
public class DatasetController {
    private final DatasetService service;

    @GetMapping
    @Operation(summary = "관리자 데이터셋 검색", description = "dataset:read 필요. 비공개 자료를 포함합니다.")
    public DatasetPageResponse search(
        @RequestParam(required = false) @Size(max = 200) String keyword,
        @RequestParam(required = false) @Size(max = 100) String category,
        @RequestParam(required = false) @Size(max = 50) String tag,
        @RequestParam(required = false) DatasetStatus status,
        @RequestParam(defaultValue = "0") @Min(0) int page,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return service.administration(keyword, category, tag, status, page, size);
    }

    @GetMapping("/{id}")
    @Operation(summary = "관리자 데이터셋 상세 및 검토 이력")
    public DatasetResponse get(@PathVariable @Positive long id) { return service.adminDetail(id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "관리자 데이터셋 등록", description = "dataset:manage 필요. publish=true이면 바로 공개합니다.")
    public DatasetResponse create(@Valid @RequestBody DatasetSaveRequest request) { return service.create(request); }

    @PutMapping("/{id}")
    @Operation(summary = "관리자 데이터셋 수정·공개 설정")
    public DatasetResponse update(@PathVariable @Positive long id, @Valid @RequestBody DatasetSaveRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/reviews")
    @Operation(summary = "데이터셋 승인·반려", description = "dataset:review 필요. PENDING 상태만 검토할 수 있으며 반려 사유는 필수입니다.")
    public DatasetResponse review(@PathVariable @Positive long id, @Valid @RequestBody DatasetReviewRequest request) {
        return service.review(id, request);
    }

    @PutMapping("/{id}/withdraw")
    @Operation(summary = "데이터셋 공개 중단")
    public DatasetResponse withdraw(@PathVariable @Positive long id, @Valid @RequestBody DatasetVersionRequest request) {
        return service.withdrawAdmin(id, request);
    }
}
