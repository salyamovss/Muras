package com.library.muras.catalog.dto.response;

import com.library.muras.catalog.enums.AccessType;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record PublicMaterialResponse(
        UUID id,
        String slug,
        String materialTypeCode,
        AccessType accessType,
        UUID countryId,
        String source,
        String rightsHolder,
        String yearOrPeriod,
        Double placeLatitude,
        Double placeLongitude,
        Set<UUID> categoryIds,
        String originalLanguageCode,
        String originalTitle,
        String originalDescription,
        Instant publishedAt,
        List<PublicTranslationResponse> translations,
        List<MaterialFileResponse> files,
        SearchMatch searchMatch
) {

    public static PublicMaterialResponse withSearchMatch(PublicMaterialResponse m, SearchMatch match) {
        return new PublicMaterialResponse(m.id, m.slug, m.materialTypeCode, m.accessType, m.countryId, m.source,
                m.rightsHolder, m.yearOrPeriod, m.placeLatitude, m.placeLongitude, m.categoryIds,
                m.originalLanguageCode, m.originalTitle, m.originalDescription, m.publishedAt, m.translations,
                m.files, match);
    }
}