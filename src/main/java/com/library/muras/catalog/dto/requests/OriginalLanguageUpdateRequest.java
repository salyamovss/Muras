package com.library.muras.catalog.dto.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OriginalLanguageUpdateRequest(
        @NotBlank
        @Size(max = 100)
        String name
) {
}
