package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.response.PublicCategoryResponse;
import com.library.muras.catalog.dto.response.PublicCountryResponse;
import com.library.muras.catalog.dto.response.PublicReferenceResponse;
import com.library.muras.catalog.service.CategoryCoverService;
import com.library.muras.catalog.service.CategoryService;
import com.library.muras.catalog.service.CountryCoverService;
import com.library.muras.catalog.service.CountryService;
import com.library.muras.catalog.service.CoverImage;
import com.library.muras.catalog.service.MaterialTypeService;
import com.library.muras.catalog.service.OriginalLanguageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

// справочники для сайта и фильтров каталога: только записи с включённым "Показывать"
@RestController
@RequestMapping("/api/v1/public")
@RequiredArgsConstructor
public class PublicReferenceController {
    private final CountryService countryService;
    private final CountryCoverService countryCoverService;
    private final CategoryService categoryService;
    private final CategoryCoverService categoryCoverService;
    private final OriginalLanguageService originalLanguageService;
    private final MaterialTypeService materialTypeService;

    @GetMapping("/countries")
    public ResponseEntity<List<PublicCountryResponse>> getCountries() {
        return ResponseEntity.ok(countryService.getVisible());
    }

    @GetMapping("/countries/{id}/cover")
    public ResponseEntity<byte[]> getCountryCover(@PathVariable("id") UUID id) {
        return image(countryCoverService.get(id));
    }

    @GetMapping("/categories")
    public ResponseEntity<List<PublicCategoryResponse>> getCategories() {
        return ResponseEntity.ok(categoryService.getVisible());
    }

    @GetMapping("/categories/{id}/cover")
    public ResponseEntity<byte[]> getCategoryCover(@PathVariable("id") UUID id) {
        return image(categoryCoverService.get(id));
    }

    @GetMapping("/original-languages")
    public ResponseEntity<List<PublicReferenceResponse>> getOriginalLanguages() {
        return ResponseEntity.ok(originalLanguageService.getVisible());
    }

    @GetMapping("/material-types")
    public ResponseEntity<List<PublicReferenceResponse>> getMaterialTypes() {
        return ResponseEntity.ok(materialTypeService.getPublic());
    }

    private static ResponseEntity<byte[]> image(CoverImage image) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic())
                .body(image.content());
    }
}
