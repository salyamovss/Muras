package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.requests.MaterialCreateRequest;
import com.library.muras.catalog.dto.response.MaterialResponse;
import com.library.muras.catalog.service.MaterialService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("api/v1/materials")
@RequiredArgsConstructor
public class MaterialController {
    private final MaterialService materialService;

    @PostMapping
    public ResponseEntity<MaterialResponse> createMaterial(@Valid @RequestBody MaterialCreateRequest request){
        MaterialResponse saved = materialService.createMaterial(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }
}
