package com.nextportal.user.auth.controller;

import com.nextportal.api.auth.service.SessionAuthenticationService;
import com.nextportal.api.error.PortalException;
import com.nextportal.api.security.SecurityProperties;
import com.nextportal.user.auth.dto.*;
import com.nextportal.user.auth.service.UserAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/user/auth")
@Tag(name = "사용자 인증")
public class UserAuthController {
    private static final String COOKIE = "portal_user_refresh";
    private final UserAuthService authentication;
    private final SecurityProperties properties;

    @PostMapping("/login")
    @Operation(summary = "사용자 로그인", description = "활성 계정과 portal:access 필요. Refresh는 HttpOnly 쿠키로 전달합니다.")
    public ResponseEntity<AccessTokenResponse> login(
        @Parameter(required = true, description = "브라우저의 허용된 실제 출처") @RequestHeader(value = "Origin", required = false) String origin, @Valid @RequestBody UserLoginRequest request
    ) {
        requireOrigin(origin);
        return issued(authentication.login(request.email(), request.password()));
    }

    @PostMapping("/refresh")
    @Operation(summary = "사용자 토큰 갱신", security = @SecurityRequirement(name = "refreshCookie"))
    public ResponseEntity<AccessTokenResponse> refresh(
        @Parameter(required = true, description = "브라우저의 허용된 실제 출처") @RequestHeader(value = "Origin", required = false) String origin,
        @Parameter(hidden = true) @CookieValue(value = COOKIE, required = false) String cookie
    ) {
        requireOrigin(origin);
        return issued(authentication.refresh(cookie));
    }

    @GetMapping("/me")
    @Operation(summary = "현재 사용자 및 권한 조회", security = @SecurityRequirement(name = "bearerAuth"))
    public UserResponse me() { return authentication.current(); }

    @PostMapping("/logout")
    @Operation(summary = "사용자 로그아웃", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Void> logout(@AuthenticationPrincipal Jwt jwt) {
        authentication.logout(jwt.getClaimAsString("sid"));
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString()).build();
    }

    private ResponseEntity<AccessTokenResponse> issued(SessionAuthenticationService.Issued issued) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
            .header(HttpHeaders.SET_COOKIE, cookie(issued.refreshCookie(), properties.refreshTtl()).toString())
            .body(new AccessTokenResponse(issued.accessToken(), "Bearer", issued.expiresIn()));
    }

    private ResponseCookie cookie(String value, Duration ttl) {
        return ResponseCookie.from(COOKIE, value).httpOnly(true).secure(properties.secureCookie())
            .sameSite("Strict").path("/api/user/auth").maxAge(ttl).build();
    }

    private void requireOrigin(String origin) {
        if (origin == null || !properties.allowedOrigins().contains(origin)) {
            throw new PortalException(HttpStatus.FORBIDDEN, "허용되지 않은 요청 출처입니다.");
        }
    }
}
