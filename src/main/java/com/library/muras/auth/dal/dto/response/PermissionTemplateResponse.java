package com.library.muras.auth.dal.dto.response;

import com.library.muras.auth.dal.enums.Permission;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record PermissionTemplateResponse(
        UUID id,
        String name,
        String description,
        Set<Permission> permissions,
        Instant updatedAt
) {
}
