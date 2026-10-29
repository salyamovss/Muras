package com.library.muras.catalog.dto.requests;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryTranslationCreateRequest(@NotBlank
                                               @Valid
                                               String languageCode,
                                               @NotBlank
                                               @Size(max = 250)
                                               String name) {
}
