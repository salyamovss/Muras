package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.requests.OriginalLanguageCreateRequest;
import com.library.muras.catalog.dto.requests.OriginalLanguageRequest;
import com.library.muras.catalog.dto.requests.OriginalLanguageUpdateRequest;
import com.library.muras.catalog.dto.response.OriginalLanguageResponse;
import com.library.muras.catalog.service.OriginalLanguageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// справочник языков оригинала: читать могут все, менять только суперадмин,
// админ может попросить добавить язык (см. SecurityConfig)
@RestController
@RequestMapping("/api/v1/original-languages")
@RequiredArgsConstructor
public class OriginalLanguageController {
    private final OriginalLanguageService originalLanguageService;

    @GetMapping
    public ResponseEntity<List<OriginalLanguageResponse>> getAll() {
        return ResponseEntity.ok(originalLanguageService.getAll());
    }

    @PostMapping
    public ResponseEntity<OriginalLanguageResponse> create(@Valid @RequestBody OriginalLanguageCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(originalLanguageService.create(request));
    }

    @PutMapping("/{code}")
    public ResponseEntity<OriginalLanguageResponse> update(@PathVariable("code") String code,
                                                           @Valid @RequestBody OriginalLanguageUpdateRequest request) {
        return ResponseEntity.ok(originalLanguageService.update(code, request));
    }

    @DeleteMapping("/{code}")
    public ResponseEntity<Void> delete(@PathVariable("code") String code) {
        originalLanguageService.delete(code);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/requests")
    public ResponseEntity<Void> requestLanguage(@Valid @RequestBody OriginalLanguageRequest request) {
        originalLanguageService.requestLanguage(request);
        return ResponseEntity.accepted().build();
    }
}
