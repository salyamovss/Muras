package com.library.muras.catalog.dto.response;

import java.util.Map;
import java.util.UUID;

// coverVersion меняется при каждой новой обложке, сайт добавляет его к ссылке на картинку
public record PublicCategoryResponse(UUID id, String slug, Map<String, String> names,
                                     Map<String, String> descriptions, Long coverVersion) {
}
