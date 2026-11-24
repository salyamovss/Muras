package com.library.muras.catalog.mapper;

import com.library.muras.catalog.dto.requests.MaterialTranslationInput;
import com.library.muras.catalog.dto.response.MaterialTranslationResponse;
import com.library.muras.catalog.entity.MaterialTranslation;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface MaterialTranslationMapper {

    @Mapping(target = "languageCode", source = "language.code")
    MaterialTranslationResponse toResponse(MaterialTranslation translation);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "material", ignore = true)
    @Mapping(target = "language", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    MaterialTranslation toEntity(MaterialTranslationInput input);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "material", ignore = true)
    @Mapping(target = "language", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntity(MaterialTranslationInput input, @MappingTarget MaterialTranslation translation);
}