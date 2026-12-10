package com.coworkhub.auth;

import java.util.Objects;

import com.coworkhub.member.Role;
import org.springframework.security.access.AccessDeniedException;

public record AccountPrincipal(String username, Role role, Long memberId) {

    public void requireAccessTo(long requestedMemberId) {
        if (role == Role.MEMBER && !Objects.equals(memberId, requestedMemberId)) {
            throw new AccessDeniedException("Solo podés acceder a tus propios datos");
        }
    }
}
