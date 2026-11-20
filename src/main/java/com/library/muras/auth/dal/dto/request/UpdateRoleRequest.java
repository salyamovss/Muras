package com.library.muras.auth.dal.dto.request;

import com.library.muras.auth.dal.enums.Role;
import jakarta.validation.constraints.NotNull;

public record UpdateRoleRequest(@NotNull Role role) {
}