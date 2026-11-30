package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.response.PublicAuthorResponse;
import com.library.muras.catalog.service.AuthorService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/public/authors")
@RequiredArgsConstructor
public class PublicAuthorController {

    private final AuthorService authorService;

    @GetMapping
    public ResponseEntity<Page<PublicAuthorResponse>> getAuthors(@RequestParam(required = false) String lang,
                                                                 @RequestParam(required = false) String search,
                                                                 @RequestParam(required = false) String letter,
                                                                 @RequestParam(defaultValue = "0") int page,
                                                                 @RequestParam(defaultValue = "24") int size) {
        return ResponseEntity.ok(authorService.getPublicAuthors(lang, search, letter, page, size));
    }

    @GetMapping("/letters")
    public ResponseEntity<List<String>> getLetters(@RequestParam(required = false) String lang) {
        return ResponseEntity.ok(authorService.getLetters(lang));
    }
}
