package com.library.muras.auth.dto.response;

import com.library.muras.auth.enums.Role;

import java.util.UUID;

public record UserResponse(UUID id,
                           String username,
                           String email,
                           Role role) {
}
