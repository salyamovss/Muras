package com.library.muras.catalog.dto.requests;

import com.library.muras.catalog.validation.LocalizedNames;
import jakarta.validation.constraints.Pattern;

import java.util.Map;

public record OriginalLanguageUpdateRequest(
        @LocalizedNames
        Map<String, String> names,

        Boolean visible,

        // новый код, если старый был введен неверно (kz вместо kk)
        @Pattern(regexp = "[a-z]{2,3}", message = "code must be 2 or 3 lowercase latin letters (ISO 639)")
        String code
) {
}
