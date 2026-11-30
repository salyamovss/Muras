package com.library.muras.notification.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SupportMessageRequest(
        @NotBlank
        @Size(max = 100)
        String name,

        @NotBlank
        @Email
        @Size(max = 254)
        String email,

        @NotBlank
        @Size(min = 10, max = 5000)
        String message,

        @Pattern(regexp = "ky|ru|en")
        String language,

        // скрытое поле формы: человек его не видит, а боты заполняют
        String website
) {
}
