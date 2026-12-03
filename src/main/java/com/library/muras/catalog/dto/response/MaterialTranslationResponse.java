package com.library.muras.catalog.dto.response;

import java.time.Instant;
import java.util.UUID;

public record MaterialTranslationResponse(
        UUID id,
        String languageCode,
        String title,
        String description,
        String keywords,
        String authorName,
        String placeOfOrigin,
        String source,
        String rightsHolder,
        Instant createdAt,
        Instant updatedAt
) {
}