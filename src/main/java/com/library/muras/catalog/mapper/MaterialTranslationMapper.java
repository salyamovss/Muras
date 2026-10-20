package com.library.muras.catalog.mapper;

import com.library.muras.catalog.dto.requests.MaterialCreateRequest;
import com.library.muras.catalog.dto.requests.MaterialTranslationCreateRequest;
import com.library.muras.catalog.dto.response.MaterialResponse;
import com.library.muras.catalog.dto.response.MaterialTranslationResponse;
import com.library.muras.catalog.entity.MaterialTranslation;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface MaterialTranslationMapper {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "material", ignore = true)
    @Mapping(target = "language", ignore = true)
    @Mapping( target = "createdAt", ignore = true)
    MaterialTranslation toEntity(MaterialTranslationCreateRequest request);
    @Mapping(target = "languageCode", source = "language.code")
    MaterialTranslationResponse toResponse(MaterialTranslation materialTranslation);
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "material", ignore = true)
    @Mapping(target = "language", ignore = true)
    @Mapping( target = "createdAt", ignore = true)
    @Mapping(target = "title", source = "originalTitle")
    @Mapping(target = "description", source = "originalDescription")
    MaterialTranslation toOriginalTranslation(MaterialCreateRequest request);
}
