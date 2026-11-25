package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.requests.MaterialFilterRequest;
import com.library.muras.catalog.dto.response.MaterialResponse;
import com.library.muras.catalog.dto.response.MaterialStatsResponse;
import com.library.muras.catalog.dto.response.PublicMaterialResponse;
import org.springframework.data.domain.Page;

public interface MaterialQueryService {

    // админ: только свои материалы (все статусы)
    Page<MaterialResponse> getMyMaterials(MaterialFilterRequest filters, int page, int size);

    // суперадмин: все материалы всех админов, с фильтром по статусу
    Page<MaterialResponse> getAllMaterials(MaterialFilterRequest filters, int page, int size);

    // сайт: только опубликованные
    Page<PublicMaterialResponse> getPublicMaterials(MaterialFilterRequest filters, int page, int size);

    PublicMaterialResponse getPublicMaterialBySlug(String slug);

    // счётчики по статусам для «Обзора»
    MaterialStatsResponse getStats();
}