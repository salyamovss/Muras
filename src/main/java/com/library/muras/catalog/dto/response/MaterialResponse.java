package com.library.muras.catalog.dto.response;

import com.library.muras.catalog.enums.AccessType;
import com.library.muras.catalog.enums.MaterialStatus;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record MaterialResponse(
        UUID id,
        String slug,
        MaterialStatus materialStatus,
        AccessType accessType,
        UUID materialTypeId,
        String materialTypeCode,
        String originalLanguageCode,
        String originalTitle,
        String originalDescription,
        String originalKeywords,
        String originalAuthorName,
        String originalPlaceOfOrigin,
        String originalSource,
        String originalRightsHolder,
        UUID countryId,
        String yearOrPeriod,
        Double placeLatitude,
        Double placeLongitude,
        Set<UUID> categoryIds,
        List<MaterialTranslationResponse> translations,
        List<MaterialFileResponse> files,
        UUID createdById,
        String createdByUsername,
        Instant publishedAt,
        Instant createdAt,
        Instant updatedAt
) {
}