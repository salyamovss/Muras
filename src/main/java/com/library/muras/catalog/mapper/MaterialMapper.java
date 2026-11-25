package com.library.muras.catalog.mapper;

import com.library.muras.catalog.dto.requests.MaterialSaveRequest;
import com.library.muras.catalog.dto.response.MaterialResponse;
import com.library.muras.catalog.entity.Category;
import com.library.muras.catalog.entity.Material;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

import java.util.UUID;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR, uses = {MaterialTranslationMapper.class, MaterialFileMapper.class})
public interface MaterialMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "slug", ignore = true)
    @Mapping(target = "materialType", ignore = true)
    @Mapping(target = "country", ignore = true)
    @Mapping(target = "categories", ignore = true)
    @Mapping(target = "translations", ignore = true)
    @Mapping(target = "files", ignore = true)
    @Mapping(target = "materialStatus", ignore = true)
    @Mapping(target = "publishedAt", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "enabled", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    Material toEntity(MaterialSaveRequest request);

    // PUT = полное состояние: null в запросе очищает поле (без IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "slug", ignore = true)
    @Mapping(target = "materialType", ignore = true)
    @Mapping(target = "country", ignore = true)
    @Mapping(target = "categories", ignore = true)
    @Mapping(target = "translations", ignore = true)
    @Mapping(target = "files", ignore = true)
    @Mapping(target = "materialStatus", ignore = true)
    @Mapping(target = "publishedAt", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "enabled", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    void updateMaterial(MaterialSaveRequest request, @MappingTarget Material material);

    @Mapping(target = "materialTypeId", source = "materialType.id")
    @Mapping(target = "materialTypeCode", source = "materialType.code")
    @Mapping(target = "countryId", source = "country.id")
    @Mapping(target = "categoryIds", source = "categories")
    @Mapping(target = "createdById", source = "createdBy.id")
    @Mapping(target = "createdByUsername", source = "createdBy.username")
    MaterialResponse toResponse(Material material);

    default UUID toId(Category category) {
        return category.getId();
    }
}