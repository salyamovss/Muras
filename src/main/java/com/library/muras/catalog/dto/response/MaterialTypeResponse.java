package com.library.muras.catalog.dto.response;

import java.util.Map;

public record MaterialTypeResponse(
        String code,
        Map<String, String> names,
        long materialsCount
) {
}
