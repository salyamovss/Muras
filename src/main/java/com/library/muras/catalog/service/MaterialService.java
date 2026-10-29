package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.requests.MaterialCreateRequest;
import com.library.muras.catalog.dto.requests.MaterialFilterRequest;
import com.library.muras.catalog.dto.requests.MaterialUpdateRequest;
import com.library.muras.catalog.dto.response.MaterialResponse;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.UUID;

public interface MaterialService {
    MaterialResponse createMaterial(MaterialCreateRequest request);
    MaterialResponse getMaterialById(UUID materialId);
    MaterialResponse updateMaterial(UUID materialId, MaterialUpdateRequest request);
    void deleteMaterialById(UUID id);
    MaterialResponse submitMaterial(UUID materialId);
    void publishMaterial(UUID materialId);
    Page<MaterialResponse> getMaterials(MaterialFilterRequest request, int page, int size);
}
