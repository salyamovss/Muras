package com.library.muras.catalog.dto.response;

public record PublicAuthorResponse(
        String name,
        long materialsCount,
        String countryCode
) {
}
