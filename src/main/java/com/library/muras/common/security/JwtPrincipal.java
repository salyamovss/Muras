package com.library.muras.common.security;

import com.library.muras.catalog.enums.Role;

import java.util.UUID;

public record JwtPrincipal(
        UUID userId,
        String email,
        Role role
) {
}

