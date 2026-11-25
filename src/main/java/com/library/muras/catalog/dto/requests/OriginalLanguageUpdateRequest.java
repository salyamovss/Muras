package com.library.muras.catalog.dto.requests;

import com.library.muras.catalog.validation.LocalizedNames;

import java.util.Map;

public record OriginalLanguageUpdateRequest(
        @LocalizedNames
        Map<String, String> names,

        Boolean visible
) {
}
