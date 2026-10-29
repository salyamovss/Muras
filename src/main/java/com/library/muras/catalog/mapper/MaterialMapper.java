package com.library.muras.catalog.mapper;

import com.library.muras.catalog.dto.requests.MaterialCreateRequest;
import com.library.muras.catalog.dto.requests.MaterialUpdateRequest;
import com.library.muras.catalog.dto.response.MaterialResponse;
import com.library.muras.catalog.entity.Author;
import com.library.muras.catalog.entity.Category;
import com.library.muras.catalog.entity.Material;
import org.mapstruct.*;

import java.util.UUID;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR, uses = MaterialTranslationMapper.class)
public interface MaterialMapper {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "slug", ignore = true)
    @Mapping(target = "materialType", ignore = true)
    @Mapping(target = "materialStatus", ignore = true)
    @Mapping(target = "publishedAt", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "categories", ignore = true)
    @Mapping(target = "authors", ignore = true)
    @Mapping(target = "translations", ignore = true)
    @Mapping(target = "files", ignore = true)
    @Mapping(target = "country" , ignore = true)
    @Mapping(target = "enabled" , ignore = true)
    @Mapping(target = "createdBy" , ignore = true)
    Material toEntity(MaterialCreateRequest request);
    @Mapping(target = "originalLanguageCode", source = "originalLanguageCode")
    @Mapping(target = "materialTypeCode", source = "materialType.code")
    @Mapping(target = "categoryIds", source = "categories")
    @Mapping(target = "authorIds", source = "authors")
    @Mapping(target = "translations", source = "translations")
    MaterialResponse toResponse(Material material);
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "slug", ignore = true)
    @Mapping(target = "materialType", ignore = true)
    @Mapping(target = "country", ignore = true)
    @Mapping(target = "categories", ignore = true)
    @Mapping(target = "authors", ignore = true)
    @Mapping(target = "files", ignore = true)
    @Mapping(target = "translations", ignore = true)
    @Mapping(target = "materialStatus", ignore = true)
    @Mapping(target = "publishedAt", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "enabled", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    void updateMaterial(MaterialUpdateRequest request, @MappingTarget Material material);


    default UUID toId(Category category) {
        return category.getId();
    }

    default UUID toId(Author author) {
        return author.getId();
    }
}

