package com.library.muras.catalog.dto.requests;

import com.library.muras.catalog.validation.LocalizedNames;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.util.Map;

public record CountrySaveRequest(
        // ISO 3166-1 alpha-3: KGZ, KAZ, UZB
        @NotBlank
        @Pattern(regexp = "[A-Z]{3}", message = "code must be 3 uppercase latin letters (ISO 3166-1 alpha-3)")
        String code,

        @LocalizedNames
        Map<String, String> names,

        Boolean visible
) {
}
