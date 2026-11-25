package com.library.muras.notification.dto.response;

import com.library.muras.auth.dal.enums.Role;

import java.util.UUID;

public record RecipientResponse(UUID id, String username, String fullName, Role role, boolean hasEmail) {
}
