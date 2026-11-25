package com.library.muras.auth.dal.dto.response;

import com.library.muras.auth.dal.enums.Permission;
import com.library.muras.auth.dal.enums.Role;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String username,
        String fullName,
        String email,
        Role role,
        Set<Permission> permissions,
        boolean enabled,
        Instant createdAt
) {
}
