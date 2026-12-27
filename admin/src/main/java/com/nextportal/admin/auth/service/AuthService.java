package com.nextportal.admin.auth.service;

import com.nextportal.api.auth.service.SessionAuthenticationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final SessionAuthenticationService authentication;

    public Issued login(String email, String password) {
        return Issued.from(authentication.login(email, password, "admin:access"));
    }

    public Issued refresh(String cookie) { return Issued.from(authentication.refresh(cookie, "admin:access")); }

    public void logout(String sid) { authentication.logout(sid); }

    public record Issued(String accessToken, long expiresIn, String refreshCookie) {
        static Issued from(SessionAuthenticationService.Issued issued) {
            return new Issued(issued.accessToken(), issued.expiresIn(), issued.refreshCookie());
        }
        @Override public String toString() { return "Issued[REDACTED]"; }
    }
}
