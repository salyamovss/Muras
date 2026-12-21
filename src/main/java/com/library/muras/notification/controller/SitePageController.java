package com.library.muras.notification.controller;

import com.library.muras.notification.dto.SitePageTexts;
import com.library.muras.notification.service.SitePageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class SitePageController {

    private final SitePageService pageService;

    @GetMapping("/api/v1/public/pages/{page}")
    public SitePageTexts getPublic(@PathVariable String page) {
        return pageService.get(page);
    }

    @PutMapping("/api/v1/settings/pages/{page}")
    public SitePageTexts update(@PathVariable String page, @Valid @RequestBody SitePageTexts texts) {
        return pageService.update(page, texts);
    }
}
