package com.library.muras.catalog.dto.response;

import java.util.Map;
import java.util.UUID;

public record CategoryResponse(
        UUID id,
        String slug,
        Map<String, String> names,
        Map<String, String> descriptions,
        Long coverVersion,
        boolean visible,
        long materialsCount
) {
}
