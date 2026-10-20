package com.library.muras.catalog.dto.response;

import java.time.Instant;
import java.util.UUID;

public record MaterialTranslationResponse(
        UUID id,
        String title,
        String description,
        String languageCode,
        Instant createdAt
) {


}
