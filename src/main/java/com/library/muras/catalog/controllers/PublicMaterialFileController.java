package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.response.FileContent;
import com.library.muras.catalog.service.MaterialFileService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/public/materials/{slug}/files")
@RequiredArgsConstructor
public class PublicMaterialFileController {

    private final MaterialFileService fileService;

    // download=true отдаёт файл как вложение, только для OPEN_ACCESS
    @GetMapping("/{fileId}")
    public ResponseEntity<InputStreamResource> getFile(@PathVariable String slug,
                                                       @PathVariable UUID fileId,
                                                       @RequestParam(defaultValue = "false") boolean download,
                                                       @RequestHeader(value = HttpHeaders.RANGE, required = false)
                                                       String range) {
        FileContent content = fileService.downloadPublished(slug, fileId, FileResponses.parseRange(range), download);
        return FileResponses.of(content, download);
    }
}
