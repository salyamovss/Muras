package com.library.muras.seo.controller;

import com.library.muras.seo.service.PageHeadService;
import com.library.muras.seo.service.SitemapService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.nio.charset.StandardCharsets;

// Вызывает nginx, см. deploy/nginx/snippets/muras-site.conf
@RestController
@RequestMapping("/api/v1/public")
@RequiredArgsConstructor
public class SeoController {

    private final PageHeadService pageHeadService;
    private final SitemapService sitemapService;

    @GetMapping("/sitemap.xml")
    public ResponseEntity<String> sitemap() {
        return ResponseEntity.ok()
                .contentType(new MediaType(MediaType.APPLICATION_XML, StandardCharsets.UTF_8))
                .body(sitemapService.render(baseUrl()));
    }

    @GetMapping("/page-head")
    public ResponseEntity<String> pageHead(@RequestHeader(name = "X-Page-Uri", defaultValue = "/") String uri) {
        return ResponseEntity.ok()
                .contentType(new MediaType(MediaType.TEXT_HTML, StandardCharsets.UTF_8))
                .body(pageHeadService.render(uri, baseUrl()));
    }

    private static String baseUrl() {
        return ServletUriComponentsBuilder.fromCurrentContextPath().toUriString();
    }
}
