package com.library.muras.catalog.dto.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record TopicRequestCreateRequest(
        @NotBlank
        @Size(max = 250)
        String name,

        @Pattern(regexp = "ky|ru|en")
        String language,

        @Size(max = 1000)
        String comment,

        UUID materialId
) {
}
