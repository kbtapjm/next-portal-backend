package com.nextportal.admin.menu.controller;

import com.nextportal.admin.menu.dto.*;
import com.nextportal.admin.menu.service.AdminMenuService;
import com.nextportal.common.menu.entity.MenuPortal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/menus")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "05. 메뉴 관리", description = "관리자·사용자 포탈의 메뉴 구성과 노출 설정")
public class AdminMenuController {
    private final AdminMenuService service;

    @GetMapping
    @Operation(operationId = "adminNavigation", summary = "내 메뉴 목록", description = "계정 권한과 노출 설정을 적용한 메뉴입니다.")
    public List<AdminNavigationResponse> navigation() {
        return service.navigation();
    }

    @GetMapping("/settings")
    @Operation(operationId = "adminMenuSettings", summary = "포탈별 메뉴 설정 조회",
        description = "menu:manage 필요. 숨긴 메뉴를 포함합니다.")
    @ApiResponse(responseCode = "200", description = "메뉴 설정", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "403", description = "관리 권한 없음", content = @Content)
    public List<AdminMenuResponse> settings(@RequestParam(defaultValue = "ADMIN") MenuPortal portal) {
        return service.settings(portal);
    }

    @PostMapping("/settings")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createAdminMenu", summary = "그룹 또는 화면 메뉴 등록",
        description = "menu:manage 필요. 그룹은 screenCode와 parentCode가 모두 null입니다. 사용자 메뉴는 단독 화면도 지원합니다.")
    @ApiResponse(responseCode = "201", description = "등록된 메뉴", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "잘못된 화면 또는 상위 메뉴", content = @Content)
    @ApiResponse(responseCode = "403", description = "관리 권한 없음", content = @Content)
    @ApiResponse(responseCode = "409", description = "중복 메뉴 코드", content = @Content)
    public AdminMenuResponse create(
        @RequestParam(defaultValue = "ADMIN") MenuPortal portal,
        @Valid @RequestBody AdminMenuCreateRequest request
    ) {
        return service.create(portal, request);
    }

    @PutMapping("/settings")
    @Operation(operationId = "updateAdminMenuSettings", summary = "포탈별 메뉴 설정 저장",
        description = "menu:manage 필요. 각 메뉴의 버전을 포함해 해당 포탈의 전체 목록을 전달합니다.")
    @ApiResponse(responseCode = "400", description = "잘못된 입력 또는 메뉴 구조",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "200", description = "메뉴 설정", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "403", description = "관리 권한 없음", content = @Content)
    @ApiResponse(responseCode = "409", description = "설정이 이미 변경됨",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public List<AdminMenuResponse> update(
        @RequestParam(defaultValue = "ADMIN") MenuPortal portal,
        @Valid @RequestBody AdminMenuUpdateRequest request
    ) {
        return service.update(portal, request);
    }
}
