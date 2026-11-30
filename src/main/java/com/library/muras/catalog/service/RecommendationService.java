package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.requests.RecommendationsRequest;
import com.library.muras.catalog.dto.response.MaterialResponse;
import com.library.muras.catalog.dto.response.PublicMaterialResponse;

import java.util.List;

public interface RecommendationService {

    List<MaterialResponse> getRecommendations();

    List<MaterialResponse> replace(RecommendationsRequest request);

    // сайт: выбранные суперадмином, а если их нет, то последние опубликованные
    List<PublicMaterialResponse> getPublicRecommendations(int limit);
}
