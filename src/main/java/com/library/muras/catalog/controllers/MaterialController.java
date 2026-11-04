package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.requests.MaterialCreateRequest;
import com.library.muras.catalog.dto.requests.MaterialFilterRequest;
import com.library.muras.catalog.dto.requests.MaterialUpdateRequest;
import com.library.muras.catalog.dto.response.MaterialResponse;
import com.library.muras.catalog.service.MaterialService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/catalog/materials")
@RequiredArgsConstructor
public class MaterialController {
    private final MaterialService materialService;

    @PostMapping()
    public ResponseEntity<MaterialResponse> createMaterial(@Valid @RequestBody MaterialCreateRequest request){
        MaterialResponse saved = materialService.createMaterial(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }
    @GetMapping("get/{materialId}")
    public ResponseEntity<MaterialResponse> getMaterialById(@PathVariable UUID materialId){
        MaterialResponse response = materialService.getMaterialById(materialId);
        return ResponseEntity.ok(response);
    }
    @PutMapping("update/{materialId}")
    public ResponseEntity<MaterialResponse> updateMaterial(@PathVariable UUID materialId, @Valid @RequestBody MaterialUpdateRequest request){
        MaterialResponse updated = materialService.updateMaterial(materialId, request);
        return ResponseEntity.ok(updated);
    }
    @DeleteMapping("delete/{materialId}")
    public ResponseEntity<Void> deleteMaterial(@PathVariable UUID materialId){
        materialService.deleteMaterialById(materialId);
        return ResponseEntity.noContent().build();
    }
    @PostMapping("submit/{materialId}")
    public ResponseEntity<MaterialResponse> submitMaterial(@PathVariable UUID materialId){
        MaterialResponse submitted = materialService.submitMaterial(materialId);
        return ResponseEntity.ok(submitted);
    }
    @PostMapping("publish/{materialId}")
    public ResponseEntity<Void> publishMaterial(@PathVariable UUID materialId){
        materialService.publishMaterial(materialId);
        return ResponseEntity.ok().build();
    }
    @GetMapping()
    public ResponseEntity<Page<MaterialResponse>>getMaterials(@ModelAttribute MaterialFilterRequest request,
                                                              @RequestParam(defaultValue = "0") int page,
                                                              @RequestParam(defaultValue = "10") int size){
        Page<MaterialResponse> pages = materialService.getMaterials(request, page, size);
        return ResponseEntity.ok(pages);
    }

}
