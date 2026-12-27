package com.nextportal.api.auth.service;

import com.nextportal.api.error.PortalException;
import com.nextportal.api.security.*;
import com.nextportal.common.member.entity.Member;
import com.nextportal.common.member.entity.MemberStatus;
import com.nextportal.common.member.repository.MemberRepository;
import jakarta.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SessionAuthenticationService {
    private final MemberRepository members;
    private final PasswordEncoder passwords;
    private final SessionStore sessions;
    private final JwtTokens tokens;
    private final SecurityProperties properties;
    private final PortalAuthorization authorization;
    private String dummyHash;

    @PostConstruct
    void initializeDummyHash() {
        dummyHash = passwords.encode(JwtTokens.randomToken());
    }

    public Issued login(String email, String password, String requiredPermission) {
        var candidate = members.findByEmail(Member.normalizeEmail(email));
        var matches = password.getBytes(StandardCharsets.UTF_8).length <= 72
            && passwords.matches(password, candidate.map(Member::getPasswordHash).orElse(dummyHash));
        var member = candidate.filter(value -> matches).filter(value -> value.getStatus() == MemberStatus.ACTIVE).orElseThrow(SessionAuthenticationService::unauthorized);
        var grants = requirePermission(member, requiredPermission);
        var sid = UUID.randomUUID().toString();
        var refresh = JwtTokens.randomToken();
        var jti = UUID.randomUUID().toString();
        var access = tokens.access(member, grants, sid, jti);
        sessions.create(sid, member.getId(), member.getAuthVersion(), grants.version(), JwtTokens.digest(refresh), jti, properties.refreshTtl());
        return new Issued(access, properties.accessTtl().toSeconds(), sid + "." + refresh);
    }
    public Issued refresh(String cookie, String requiredPermission) {
        var parts = Optional.ofNullable(cookie).map(value -> value.split("\\.", 2))
            .filter(value -> value.length == 2).orElseThrow(SessionAuthenticationService::unauthorized);
        var sid = parts[0];
        var previous = JwtTokens.digest(parts[1]);
        var session = sessions.find(sid).filter(value -> value.refreshHash().equals(previous)).orElseThrow(SessionAuthenticationService::unauthorized);
        var member = members.findById(session.memberId()).filter(value -> value.getStatus() == MemberStatus.ACTIVE)
            .filter(value -> value.getAuthVersion() == session.version()).orElseThrow(SessionAuthenticationService::unauthorized);
        var grants = requirePermission(member, requiredPermission);
        Optional.of(grants.version()).filter(session.authorizationVersion()::equals).orElseThrow(SessionAuthenticationService::unauthorized);
        var refresh = JwtTokens.randomToken();
        var jti = UUID.randomUUID().toString();
        var access = tokens.access(member, grants, sid, jti);
        Optional.of(sessions.rotate(sid, previous, JwtTokens.digest(refresh), jti, properties.refreshTtl()))
            .filter(Boolean::booleanValue).orElseThrow(SessionAuthenticationService::unauthorized);
        return new Issued(access, properties.accessTtl().toSeconds(), sid + "." + refresh);
    }
    public void logout(String sid) { sessions.delete(sid); }
    private PortalAuthorization.Snapshot requirePermission(Member member, String requiredPermission) {
        return Optional.of(authorization.forMember(member.getId())).filter(grants -> grants.permissions().contains(requiredPermission))
            .orElseThrow(SessionAuthenticationService::unauthorized);
    }
    private static PortalException unauthorized() { return new PortalException(HttpStatus.UNAUTHORIZED, "인증 정보가 올바르지 않습니다."); }
    public record Issued(String accessToken, long expiresIn, String refreshCookie) {
        @Override public String toString() { return "Issued[REDACTED]"; }
    }
}
