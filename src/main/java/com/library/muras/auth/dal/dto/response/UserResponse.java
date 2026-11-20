package com.library.muras.auth.dal.dto.response;

import com.library.muras.auth.dal.enums.Role;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String username,
        Role role,
        boolean enabled,
        Instant createdAt
) {
}