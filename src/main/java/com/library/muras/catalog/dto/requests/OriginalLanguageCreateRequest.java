package com.library.muras.catalog.dto.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record OriginalLanguageCreateRequest(
        // код ISO 639: 2 буквы (kk, uz) или 3 буквы, если двухбуквенного нет (chg)
        @NotBlank
        @Pattern(regexp = "[a-z]{2,3}", message = "code must be 2 or 3 lowercase latin letters (ISO 639)")
        String code,

        @NotBlank
        @Size(max = 100)
        String name
) {
}
