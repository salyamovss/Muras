package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.response.MaterialTypeResponse;
import com.library.muras.catalog.service.MaterialTypeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/material-types")
@RequiredArgsConstructor
public class MaterialTypeController {
    private final MaterialTypeService materialTypeService;

    @GetMapping
    public ResponseEntity<List<MaterialTypeResponse>> getAll() {
        return ResponseEntity.ok(materialTypeService.getAll());
    }
}
