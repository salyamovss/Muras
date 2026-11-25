package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.response.PublicCategoryResponse;
import com.library.muras.catalog.dto.response.PublicCountryResponse;
import com.library.muras.catalog.dto.response.PublicReferenceResponse;
import com.library.muras.catalog.service.CategoryService;
import com.library.muras.catalog.service.CountryService;
import com.library.muras.catalog.service.MaterialTypeService;
import com.library.muras.catalog.service.OriginalLanguageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// справочники для сайта и фильтров каталога: только записи с включённым "Показывать"
@RestController
@RequestMapping("/api/v1/public")
@RequiredArgsConstructor
public class PublicReferenceController {
    private final CountryService countryService;
    private final CategoryService categoryService;
    private final OriginalLanguageService originalLanguageService;
    private final MaterialTypeService materialTypeService;

    @GetMapping("/countries")
    public ResponseEntity<List<PublicCountryResponse>> getCountries() {
        return ResponseEntity.ok(countryService.getVisible());
    }

    @GetMapping("/categories")
    public ResponseEntity<List<PublicCategoryResponse>> getCategories() {
        return ResponseEntity.ok(categoryService.getVisible());
    }

    @GetMapping("/original-languages")
    public ResponseEntity<List<PublicReferenceResponse>> getOriginalLanguages() {
        return ResponseEntity.ok(originalLanguageService.getVisible());
    }

    @GetMapping("/material-types")
    public ResponseEntity<List<PublicReferenceResponse>> getMaterialTypes() {
        return ResponseEntity.ok(materialTypeService.getPublic());
    }
}
