package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.response.FileContent;
import com.library.muras.catalog.dto.response.MaterialFileResponse;
import com.library.muras.catalog.enums.FileRole;
import com.library.muras.catalog.service.MaterialFileService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/catalog/materials/{materialId}/files")
@RequiredArgsConstructor
public class MaterialFileController {

    private final MaterialFileService fileService;

    // PRIMARY определяет тип материала (PDF, IMAGE, AUDIO, VIDEO)
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<MaterialFileResponse> upload(@PathVariable UUID materialId,
                                                       @RequestPart("file") MultipartFile file,
                                                       @RequestParam(defaultValue = "PRIMARY") FileRole role) {
        return ResponseEntity.status(HttpStatus.CREATED).body(fileService.upload(materialId, file, role));
    }

    @GetMapping
    public ResponseEntity<List<MaterialFileResponse>> getFiles(@PathVariable UUID materialId) {
        return ResponseEntity.ok(fileService.getFiles(materialId));
    }

    @GetMapping("/{fileId}/content")
    public ResponseEntity<InputStreamResource> download(@PathVariable UUID materialId,
                                                        @PathVariable UUID fileId,
                                                        @RequestHeader(value = HttpHeaders.RANGE, required = false)
                                                        String range) {
        FileContent content = fileService.download(materialId, fileId, FileResponses.parseRange(range));
        return FileResponses.of(content, false);
    }

    // сделать файл основным, обложкой или дополнительным; прежний основной становится дополнительным
    @PutMapping("/{fileId}/role")
    public ResponseEntity<MaterialFileResponse> changeRole(@PathVariable UUID materialId,
                                                           @PathVariable UUID fileId,
                                                           @RequestParam FileRole role) {
        return ResponseEntity.ok(fileService.changeRole(materialId, fileId, role));
    }

    @DeleteMapping("/{fileId}")
    public ResponseEntity<Void> delete(@PathVariable UUID materialId, @PathVariable UUID fileId) {
        fileService.delete(materialId, fileId);
        return ResponseEntity.noContent().build();
    }
}
