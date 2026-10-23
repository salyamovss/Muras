package com.library.muras.catalog.dto.requests;


import com.library.muras.catalog.entity.Country;
import com.library.muras.catalog.enums.AccessType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.util.Set;
import java.util.UUID;

public record MaterialUpdateRequest(
        String originalTitle,
        String originalDescription,
        String originalLanguageCode,
        AccessType accessType,
        UUID countryId,
        String source,
        String rightsHolder,
        @Min(1)
        @Max(2100)
        Integer year,
        Set<UUID> categoryIds,
        Set<UUID> authorIds

) {
}
