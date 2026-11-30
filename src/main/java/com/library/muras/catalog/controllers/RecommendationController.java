package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.requests.RecommendationsRequest;
import com.library.muras.catalog.dto.response.MaterialResponse;
import com.library.muras.catalog.service.RecommendationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/recommendations")
@RequiredArgsConstructor
public class RecommendationController {

    private final RecommendationService recommendationService;

    @GetMapping
    public List<MaterialResponse> getRecommendations() {
        return recommendationService.getRecommendations();
    }

    @PutMapping
    public List<MaterialResponse> replace(@Valid @RequestBody RecommendationsRequest request) {
        return recommendationService.replace(request);
    }
}
