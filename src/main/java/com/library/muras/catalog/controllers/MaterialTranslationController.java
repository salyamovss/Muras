package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.requests.MaterialTranslationCreateRequest;
import com.library.muras.catalog.dto.requests.MaterialTranslationUpdateRequest;
import com.library.muras.catalog.dto.response.MaterialTranslationResponse;
import com.library.muras.catalog.service.MaterialTranslationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/catalog/materials/{materialId}/translations")
@RequiredArgsConstructor
public class MaterialTranslationController {
    private final MaterialTranslationService translationService;

    @PostMapping()
    public ResponseEntity<MaterialTranslationResponse> addTranslation(@PathVariable UUID materialId,
                                                                      @Valid @RequestBody MaterialTranslationCreateRequest request){
        MaterialTranslationResponse translationResponse = translationService.addTranslation(materialId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(translationResponse);
    }
    @PutMapping("/{translationId}")
    public ResponseEntity<MaterialTranslationResponse> updateTranslation(@PathVariable UUID materialId, @Valid
                                                                         @RequestBody MaterialTranslationUpdateRequest request,
                                                                         @PathVariable UUID translationId){
        MaterialTranslationResponse response = translationService.updateTranslation(materialId, request, translationId);
        return ResponseEntity.ok(response);
    }
    @GetMapping()
    public ResponseEntity<List<MaterialTranslationResponse>> getAllMaterials(@PathVariable UUID materialId){
        List<MaterialTranslationResponse> list = translationService.getAllTranslations(materialId);
        return ResponseEntity.ok(list);
    }
    @GetMapping("/{translationId}")
    public ResponseEntity<MaterialTranslationResponse> getTranslationById(@PathVariable UUID materialId, @PathVariable UUID translationId){
        MaterialTranslationResponse translationResponse = translationService.getTranslationById(materialId, translationId);
        return ResponseEntity.ok(translationResponse);
    }
}
