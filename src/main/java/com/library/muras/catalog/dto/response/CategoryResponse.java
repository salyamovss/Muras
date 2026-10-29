package com.library.muras.catalog.dto.response;

import com.library.muras.catalog.entity.CategoryTranslation;

import java.util.List;

public record CategoryResponse(String slug,
                               List<CategoryTranslationResponse> categoryTranslations) {

}
