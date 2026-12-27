package com.nextportal.user.menu.controller;

import com.nextportal.user.menu.dto.UserMenuResponse;
import com.nextportal.user.menu.service.UserMenuService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/user/menus")
@Tag(name = "03. 사용자 메뉴", description = "로그인한 계정에서 사용할 수 있는 메뉴")
@SecurityRequirement(name = "bearerAuth")
public class UserMenuController {
    private final UserMenuService service;

    @GetMapping
    @Operation(operationId = "userNavigation", summary = "사용자 메뉴 조회",
        description = "상위 메뉴는 screenCode가 없으며 하위 메뉴의 parentCode로 연결합니다.")
    public List<UserMenuResponse> navigation() {
        return service.navigation();
    }
}
