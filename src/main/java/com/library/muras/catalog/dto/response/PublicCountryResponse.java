package com.library.muras.catalog.dto.response;

import java.util.Map;
import java.util.UUID;

public record PublicCountryResponse(
        UUID id,
        String code,
        Map<String, String> names,
        boolean defaultCountry,
        Long coverVersion
) {
}
