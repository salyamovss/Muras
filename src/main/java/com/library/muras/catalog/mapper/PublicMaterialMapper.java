package com.library.muras.catalog.mapper;

import com.library.muras.catalog.dto.response.PublicMaterialResponse;
import com.library.muras.catalog.dto.response.PublicTranslationResponse;
import com.library.muras.catalog.entity.Category;
import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.entity.MaterialTranslation;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.util.UUID;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR, uses = MaterialFileMapper.class)
public interface PublicMaterialMapper {

    @Mapping(target = "materialTypeCode", source = "materialType.code")
    @Mapping(target = "countryId", source = "country.id")
    @Mapping(target = "categoryIds", source = "categories")
    @Mapping(target = "searchMatch", ignore = true)
    PublicMaterialResponse toResponse(Material material);

    @Mapping(target = "languageCode", source = "language.code")
    PublicTranslationResponse toTranslation(MaterialTranslation translation);

    default UUID toId(Category category) {
        return category.getId();
    }
}