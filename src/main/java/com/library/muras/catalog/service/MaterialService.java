package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.requests.MaterialCreateRequest;
import com.library.muras.catalog.dto.response.MaterialResponse;

public interface MaterialService {
    MaterialResponse createMaterial(MaterialCreateRequest request);
}
