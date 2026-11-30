package com.library.muras.notification.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

// пустой email = вернуть адрес по умолчанию
public record SupportSettingsRequest(
        @Email
        @Size(max = 254)
        String email
) {
}
