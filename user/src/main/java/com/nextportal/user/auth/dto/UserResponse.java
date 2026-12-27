package com.nextportal.user.auth.dto;

import com.nextportal.common.member.entity.Member;
import java.util.List;

public record UserResponse(long id, String email, String name, List<String> roles, List<String> permissions) {
    public static UserResponse from(Member member) {
        return new UserResponse(member.getId(), member.getEmail(), member.getName(), member.roleCodes(), member.permissionCodes());
    }
}
