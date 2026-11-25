package com.library.muras.catalog.dto.response;

import java.util.Map;
import java.util.UUID;

public record PublicCategoryResponse(UUID id, String slug, Map<String, String> names) {
}
