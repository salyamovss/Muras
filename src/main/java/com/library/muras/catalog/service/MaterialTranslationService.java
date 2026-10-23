package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.requests.MaterialTranslationCreateRequest;
import com.library.muras.catalog.dto.requests.MaterialTranslationUpdateRequest;
import com.library.muras.catalog.dto.response.MaterialTranslationResponse;

import java.util.List;
import java.util.UUID;

public interface MaterialTranslationService {
    MaterialTranslationResponse addTranslation(UUID materialId, MaterialTranslationCreateRequest request);
    MaterialTranslationResponse updateTranslation(UUID materialId, MaterialTranslationUpdateRequest request, UUID materialTranslationId);
    List<MaterialTranslationResponse> getAllTranslations(UUID materialId);
    MaterialTranslationResponse getTranslationById(UUID materialId, UUID translationId);
}
