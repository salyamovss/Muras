package com.library.muras.auth.dal.dto.request;

import com.library.muras.auth.dal.enums.Permission;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record PermissionTemplateRequest(
        @NotBlank
        @Size(max = 100)
        String name,

        @Size(max = 500)
        String description,

        @NotNull
        Set<@NotNull Permission> permissions
) {
}
