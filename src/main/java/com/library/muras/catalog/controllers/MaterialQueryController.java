package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.requests.MaterialFilterRequest;
import com.library.muras.catalog.dto.response.MaterialResponse;
import com.library.muras.catalog.dto.response.MaterialStatsResponse;
import com.library.muras.catalog.service.MaterialQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/catalog/materials")
@RequiredArgsConstructor
public class MaterialQueryController {

    private final MaterialQueryService queryService;

    // «Мои материалы» (админ)
    @GetMapping("/my")
    public ResponseEntity<Page<MaterialResponse>> getMyMaterials(@ModelAttribute MaterialFilterRequest filters,
                                                                 @RequestParam(defaultValue = "0") int page,
                                                                 @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(queryService.getMyMaterials(filters, page, size));
    }

    @GetMapping("/stats")
    public ResponseEntity<MaterialStatsResponse> getStats() {
        return ResponseEntity.ok(queryService.getStats());
    }

    // архив всех материалов (суперадмин), фильтр ?status=...
    @GetMapping
    public ResponseEntity<Page<MaterialResponse>> getAllMaterials(@ModelAttribute MaterialFilterRequest filters,
                                                                  @RequestParam(defaultValue = "0") int page,
                                                                  @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(queryService.getAllMaterials(filters, page, size));
    }
}