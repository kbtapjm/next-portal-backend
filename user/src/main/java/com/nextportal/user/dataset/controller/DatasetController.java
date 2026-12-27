package com.nextportal.user.dataset.controller;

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
@RequestMapping("/api/user/datasets")
@Tag(name = "데이터 카탈로그", description = "승인된 카탈로그와 본인 등록 내역. portal:access 및 작업별 권한이 필요합니다.")
public class DatasetController {
    private final DatasetService service;

    @GetMapping
    @Operation(summary = "승인·공개된 데이터셋 검색")
    public DatasetPageResponse catalog(
        @RequestParam(required = false) @Size(max = 200) String keyword,
        @RequestParam(required = false) @Size(max = 100) String category,
        @RequestParam(required = false) @Size(max = 50) String tag,
        @RequestParam(defaultValue = "0") @Min(0) int page,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) { return service.catalog(keyword, category, tag, page, size); }

    @GetMapping("/mine")
    @Operation(summary = "본인 데이터셋 및 승인 상태 검색")
    public DatasetPageResponse mine(
        @RequestParam(required = false) @Size(max = 200) String keyword,
        @RequestParam(required = false) DatasetStatus status,
        @RequestParam(defaultValue = "0") @Min(0) int page,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) { return service.mine(keyword, status, page, size); }

    @GetMapping("/{id}")
    @Operation(summary = "승인된 데이터셋 또는 본인 데이터셋 상세")
    public DatasetResponse get(@PathVariable @Positive long id) { return service.userDetail(id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "데이터셋 등록 신청", description = "등록 즉시 PENDING. publish=true는 허용하지 않습니다.")
    public DatasetResponse submit(@Valid @RequestBody DatasetSaveRequest request) { return service.submit(request); }

    @PutMapping("/{id}")
    @Operation(summary = "본인 데이터셋 수정·재신청", description = "승인된 자료도 PENDING으로 전환되어 재승인 전까지 일반 카탈로그에서 제외됩니다.")
    public DatasetResponse update(@PathVariable @Positive long id, @Valid @RequestBody DatasetSaveRequest request) {
        return service.resubmit(id, request);
    }

    @PutMapping("/{id}/withdraw")
    @Operation(summary = "본인 신청 취소·공개 중단")
    public DatasetResponse withdraw(@PathVariable @Positive long id, @Valid @RequestBody DatasetVersionRequest request) {
        return service.withdrawOwn(id, request);
    }
}
