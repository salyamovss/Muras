package com.library.muras.catalog.mapper;

import com.library.muras.catalog.dto.response.MaterialFileResponse;
import com.library.muras.catalog.entity.MaterialFile;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface MaterialFileMapper {

    MaterialFileResponse toResponse(MaterialFile file);

    List<MaterialFileResponse> toResponses(List<MaterialFile> files);
}
