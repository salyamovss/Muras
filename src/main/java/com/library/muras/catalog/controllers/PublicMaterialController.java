package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.requests.MaterialFilterRequest;
import com.library.muras.catalog.dto.response.PublicMaterialResponse;
import com.library.muras.catalog.service.MaterialQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/public/materials")
@RequiredArgsConstructor
public class PublicMaterialController {

    private final MaterialQueryService queryService;

    @GetMapping
    public ResponseEntity<Page<PublicMaterialResponse>> getMaterials(@ModelAttribute MaterialFilterRequest filters,
                                                                     @RequestParam(defaultValue = "0") int page,
                                                                     @RequestParam(defaultValue = "12") int size) {
        return ResponseEntity.ok(queryService.getPublicMaterials(filters, page, size));
    }

    @GetMapping("/{slug}")
    public ResponseEntity<PublicMaterialResponse> getBySlug(@PathVariable String slug) {
        return ResponseEntity.ok(queryService.getPublicMaterialBySlug(slug));
    }
}