package com.library.muras.catalog.dto.response;

public record PublicTranslationResponse(
        String languageCode,
        String title,
        String description,
        String keywords,
        String authorName,
        String placeOfOrigin,
        String source,
        String rightsHolder
) {
}