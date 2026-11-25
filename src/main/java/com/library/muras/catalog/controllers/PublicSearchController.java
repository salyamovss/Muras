package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.response.SearchSuggestionsResponse;
import com.library.muras.catalog.service.SearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/search")
@RequiredArgsConstructor
public class PublicSearchController {

    private final SearchService searchService;

    @GetMapping("/suggestions")
    public ResponseEntity<SearchSuggestionsResponse> suggest(@RequestParam(defaultValue = "") String q,
                                                             @RequestParam(required = false) String lang) {
        return ResponseEntity.ok(searchService.suggest(q, lang));
    }
}
