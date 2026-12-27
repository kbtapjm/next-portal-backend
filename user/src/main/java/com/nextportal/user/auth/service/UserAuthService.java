package com.nextportal.user.auth.service;

import com.nextportal.api.auth.service.SessionAuthenticationService;
import com.nextportal.api.error.PortalException;
import com.nextportal.api.security.CurrentActor;
import com.nextportal.common.member.repository.MemberRepository;
import com.nextportal.user.auth.dto.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserAuthService {
    private final SessionAuthenticationService authentication;
    private final MemberRepository members;

    public SessionAuthenticationService.Issued login(String email, String password) {
        return authentication.login(email, password, "portal:access");
    }

    public SessionAuthenticationService.Issued refresh(String cookie) { return authentication.refresh(cookie, "portal:access"); }

    public void logout(String sid) { authentication.logout(sid); }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('portal:access')")
    public UserResponse current() {
        return UserResponse.from(members.findById(CurrentActor.id())
            .orElseThrow(() -> new PortalException(HttpStatus.UNAUTHORIZED, "계정을 찾을 수 없습니다.")));
    }
}
