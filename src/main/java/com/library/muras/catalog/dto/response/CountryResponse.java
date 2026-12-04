package com.library.muras.catalog.dto.response;

import java.util.Map;
import java.util.UUID;

public record CountryResponse(
        UUID id,
        String code,
        Map<String, String> names,
        Long coverVersion,
        boolean visible,
        boolean defaultCountry,
        long materialsCount
) {
}
