package com.library.muras.auth.dal.dto.request;

import com.library.muras.auth.dal.enums.Permission;
import com.library.muras.auth.dal.enums.Role;
import jakarta.validation.constraints.NotNull;

import java.util.Set;

public record UpdateAccessRequest(@NotNull Role role, @NotNull Set<Permission> permissions) {
}
