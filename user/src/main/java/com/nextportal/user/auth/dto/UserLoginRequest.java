package com.nextportal.user.auth.dto;

import jakarta.validation.constraints.*;

public record UserLoginRequest(
    @NotBlank @Email @Size(max = 254) String email,
    @NotBlank @Size(max = 72) String password
) {
    @Override public String toString() { return "UserLoginRequest[REDACTED]"; }
}
