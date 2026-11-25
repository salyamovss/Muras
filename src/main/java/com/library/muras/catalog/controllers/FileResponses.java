package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.response.FileContent;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRange;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.nio.charset.StandardCharsets;
import java.util.List;

// общая сборка ответа с файлом: Range нужен, чтобы перематывать аудио и видео
final class FileResponses {

    private FileResponses() {
    }

    // несколько диапазонов в одном запросе не поддерживаем, берём первый;
    // кривой заголовок игнорируем и отдаём файл целиком
    static HttpRange parseRange(String header) {
        if (header == null || header.isBlank()) {
            return null;
        }
        try {
            List<HttpRange> ranges = HttpRange.parseRanges(header);
            return ranges.isEmpty() ? null : ranges.getFirst();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    static ResponseEntity<InputStreamResource> of(FileContent content, boolean asAttachment) {
        ContentDisposition disposition = (asAttachment ? ContentDisposition.attachment() : ContentDisposition.inline())
                .filename(content.fileName(), StandardCharsets.UTF_8)
                .build();

        ResponseEntity.BodyBuilder response = ResponseEntity
                .status(content.partial() ? HttpStatus.PARTIAL_CONTENT : HttpStatus.OK)
                .contentType(MediaType.parseMediaType(content.contentType()))
                .contentLength(content.length())
                .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString());
        if (content.partial()) {
            response.header(HttpHeaders.CONTENT_RANGE,
                    "bytes " + content.start() + "-" + content.end() + "/" + content.totalSize());
        }
        return response.body(new InputStreamResource(content.stream()));
    }
}
