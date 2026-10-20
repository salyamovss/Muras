package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.requests.MaterialTranslationCreateRequest;
import com.library.muras.catalog.dto.response.MaterialTranslationResponse;

import java.util.UUID;

public interface MaterialTranslationService {
    MaterialTranslationResponse addTranslation(UUID materialId, MaterialTranslationCreateRequest request);
}
