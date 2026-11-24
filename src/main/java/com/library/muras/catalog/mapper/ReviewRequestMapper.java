package com.library.muras.catalog.mapper;

import com.library.muras.catalog.dto.response.ReviewRequestResponse;
import com.library.muras.catalog.entity.ReviewRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ReviewRequestMapper {

    @Mapping(target = "materialId", source = "material.id")
    @Mapping(target = "requestedById", source = "requestedBy.id")
    @Mapping(target = "requestedByUsername", source = "requestedBy.username")
    @Mapping(target = "decidedById", source = "decidedBy.id")
    @Mapping(target = "decidedByUsername", source = "decidedBy.username")
    ReviewRequestResponse toResponse(ReviewRequest request);
}