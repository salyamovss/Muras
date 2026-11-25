package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.response.MaterialTypeResponse;
import com.library.muras.catalog.dto.response.PublicReferenceResponse;

import java.util.List;

// типы материалов определяются по формату файла, поэтому справочник только для чтения
public interface MaterialTypeService {
    List<MaterialTypeResponse> getAll();
    List<PublicReferenceResponse> getPublic();
}
