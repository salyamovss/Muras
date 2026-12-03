package com.library.muras.catalog.dto.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record MaterialTranslationInput(
        @NotBlank
        @Pattern(regexp = "ky|ru|en", message = "languageCode must be ky, ru or en")
        String languageCode,

        @NotBlank
        @Size(max = 255)
        String title,

        String description,

        @Size(max = 500)
        String keywords,

        @Size(max = 255)
        String authorName,

        @Size(max = 255)
        String placeOfOrigin,

        @Size(max = 250)
        String source,

        @Size(max = 250)
        String rightsHolder
) {
}