package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.requests.MaterialTranslationCreateRequest;
import com.library.muras.catalog.dto.response.MaterialResponse;
import com.library.muras.catalog.dto.response.MaterialTranslationResponse;
import com.library.muras.catalog.service.MaterialTranslationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/materials/{materialId}/translations")
@RequiredArgsConstructor
public class MaterialTranslationController {
    private final MaterialTranslationService translationService;

    @PostMapping()
    public ResponseEntity<MaterialTranslationResponse> addTranslation(@PathVariable UUID materialId,
                                                                      @Valid @RequestBody MaterialTranslationCreateRequest request){
        MaterialTranslationResponse translationResponse = translationService.addTranslation(materialId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(translationResponse);
    }
}
