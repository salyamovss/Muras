package com.library.muras.catalog.dto.response;

public record OriginalLanguageResponse(
        String code,
        String name,
        // true для ky, ru, en: отдельная версия оригинала не нужна, она совпадает с основной версией
        boolean main
) {
}
