package com.library.muras.catalog.dto.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record OriginalLanguageRequest(
        @NotBlank
        @Size(max = 100)
        String name,

        @Pattern(regexp = "[a-z]{2,3}", message = "code must be 2 or 3 lowercase latin letters (ISO 639)")
        String code,

        @Size(max = 1000)
        String comment
) {
}
