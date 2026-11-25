package com.library.muras.catalog.dto.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// versionCode пустой, если замечание ко всему материалу (сведения, файлы)
public record ReviewRemarkRequest(
        @Pattern(regexp = "ky|ru|en|original")
        String versionCode,

        @NotBlank
        @Size(max = 2000)
        String text
) {
}
