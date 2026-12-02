package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.requests.TranslateRequest;
import com.library.muras.catalog.dto.response.TranslateResponse;
import com.library.muras.catalog.dto.response.TranslationStatusResponse;
import com.library.muras.catalog.service.TranslationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/catalog/translations")
@RequiredArgsConstructor
public class TranslationController {

    private final TranslationService translationService;

    @GetMapping("/status")
    public TranslationStatusResponse status() {
        return new TranslationStatusResponse(translationService.isEnabled());
    }

    @PostMapping
    public TranslateResponse translate(@Valid @RequestBody TranslateRequest request) {
        return translationService.translate(request);
    }
}
