package com.library.muras.notification.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SupportReplyRequest(
        @NotBlank
        @Size(max = 200)
        String subject,

        @NotBlank
        @Size(max = 10000)
        String text
) {
}
