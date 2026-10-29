package com.library.muras.catalog.mapper;

import com.library.muras.catalog.dto.requests.CategoryCreateRequest;
import com.library.muras.catalog.dto.response.CategoryResponse;
import com.library.muras.catalog.dto.response.CategoryTranslationResponse;
import com.library.muras.catalog.entity.Category;
import com.library.muras.catalog.entity.CategoryTranslation;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface CategoryMapper {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "materials", ignore = true)
    @Mapping(target = "translations", ignore = true)
    Category toEntity(CategoryCreateRequest request);
    @Mapping(target = "categoryTranslations", source = "translations")
    CategoryResponse toResponse(Category category);
    @Mapping(target = "languageCode", source = "language.code")
    CategoryTranslationResponse toTranslationResponse(CategoryTranslation translation);
}
