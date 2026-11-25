package com.library.muras.catalog.mapper;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.catalog.dto.response.ReviewRemarkResponse;
import com.library.muras.catalog.dto.response.ReviewRequestListItem;
import com.library.muras.catalog.dto.response.ReviewRequestResponse;
import com.library.muras.catalog.entity.MaterialTranslation;
import com.library.muras.catalog.entity.ReviewRemark;
import com.library.muras.catalog.entity.ReviewRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ReviewRequestMapper {

    @Mapping(target = "materialId", source = "material.id")
    @Mapping(target = "requestedById", source = "requestedBy.id")
    @Mapping(target = "requestedByUsername", source = "requestedBy.username")
    @Mapping(target = "requestedByName", source = "requestedBy", qualifiedByName = "displayName")
    @Mapping(target = "decidedById", source = "decidedBy.id")
    @Mapping(target = "decidedByUsername", source = "decidedBy.username")
    @Mapping(target = "decidedByName", source = "decidedBy", qualifiedByName = "displayName")
    ReviewRequestResponse toResponse(ReviewRequest request);

    @Mapping(target = "reviewRequestId", source = "reviewRequest.id")
    @Mapping(target = "createdById", source = "createdBy.id")
    @Mapping(target = "createdByName", source = "createdBy", qualifiedByName = "displayName")
    ReviewRemarkResponse toResponse(ReviewRemark remark);

    @Mapping(target = "materialId", source = "material.id")
    @Mapping(target = "materialTitles", source = "material.translations")
    @Mapping(target = "materialTypeCode", source = "material.materialType.code")
    @Mapping(target = "materialStatus", source = "material.materialStatus")
    @Mapping(target = "requestedById", source = "requestedBy.id")
    @Mapping(target = "requestedByName", source = "requestedBy", qualifiedByName = "displayName")
    @Mapping(target = "decidedByName", source = "decidedBy", qualifiedByName = "displayName")
    @Mapping(target = "remarksCount", expression = "java(request.getRemarks().size())")
    ReviewRequestListItem toListItem(ReviewRequest request);

    @Named("displayName")
    default String displayName(User user) {
        return user == null ? null : user.displayName();
    }

    default Map<String, String> titles(List<MaterialTranslation> translations) {
        return translations.stream()
                .collect(Collectors.toMap(t -> t.getLanguage().getCode(), MaterialTranslation::getTitle));
    }
}
