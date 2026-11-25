package com.library.muras.auth.dal.dto.request;

import com.library.muras.auth.dal.enums.Permission;
import com.library.muras.auth.dal.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record RegisterRequest(
        @NotBlank
        @Size(min = 3, max = 30)
        @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "Only letters, digits, dot, underscore and dash")
        String username,

        @NotBlank
        @Size(min = 8, max = 72)
        String password,

        @NotBlank
        @Size(max = 100)
        String fullName,

        @NotBlank
        @Email
        @Size(max = 255)
        String email,

        @NotNull
        Role role,

        // если не передать, выдаются права по умолчанию для роли
        Set<Permission> permissions
) {
}
