package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.response.PublicMaterialResponse;
import com.library.muras.catalog.service.RecommendationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/public/recommendations")
@RequiredArgsConstructor
public class PublicRecommendationController {

    private final RecommendationService recommendationService;

    @GetMapping
    public List<PublicMaterialResponse> getRecommendations(@RequestParam(defaultValue = "8") int limit) {
        return recommendationService.getPublicRecommendations(limit);
    }
}
