package com.library.muras.notification.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Set;
import java.util.UUID;

public record MessageRequest(
        // для админа можно не указывать: письмо уйдёт всем суперадминам
        Set<UUID> recipientIds,

        @NotBlank
        @Size(max = 200)
        String subject,

        @NotBlank
        @Size(max = 5000)
        String text
) {
}
