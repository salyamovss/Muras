package com.library.muras.catalog.dto.requests;

import com.library.muras.catalog.validation.LocalizedNames;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Map;

public record CategorySaveRequest(
        @NotBlank
        @Size(max = 250)
        @Pattern(regexp = "[a-z0-9]+(-[a-z0-9]+)*", message = "slug must contain only lowercase latin letters, digits and hyphens")
        String slug,

        @LocalizedNames(max = 250)
        Map<String, String> names,

        // описание необязательно, на любом из языков сайта
        Map<String, @Size(max = 300) String> descriptions,

        Boolean visible
) {
}
