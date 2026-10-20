package com.library.muras.catalog.dto.response;

import com.library.muras.catalog.dto.requests.MaterialTranslationCreateRequest;
import com.library.muras.catalog.enums.MaterialStatus;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record MaterialResponse(
        UUID id,
        String originalLanguageCode,
        String originalTitle,
        String originalDescription,
        String materialTypeCode,
        MaterialStatus materialStatus,
        Instant publishedAt,
        Instant createdAt,
        List<MaterialTranslationResponse> translations,
        Set<UUID>categoryIds,
        Set<UUID> authorIds
) {
}
