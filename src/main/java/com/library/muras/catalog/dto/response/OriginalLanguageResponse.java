package com.library.muras.catalog.dto.response;

import java.util.Map;

public record OriginalLanguageResponse(
        String code,
        Map<String, String> names,
        // true для ky, ru, en: отдельная версия оригинала не нужна, она совпадает с основной версией
        boolean main,
        boolean visible,
        long materialsCount
) {
}
