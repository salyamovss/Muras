package com.library.muras.catalog.dto.response;

import java.util.List;
import java.util.UUID;

// id нужен фронтенду, чтобы открыть или удалить категорию и выбрать её в материале
public record CategoryResponse(UUID id,
                               String slug,
                               List<CategoryTranslationResponse> categoryTranslations) {

}
