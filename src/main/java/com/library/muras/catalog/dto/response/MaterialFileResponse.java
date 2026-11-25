package com.library.muras.catalog.dto.response;

import com.library.muras.catalog.enums.FileRole;

import java.time.Instant;
import java.util.UUID;

public record MaterialFileResponse(
        UUID id,
        FileRole fileRole,
        String originalFileName,
        String contentType,
        Long sizeBytes,
        Instant createdAt
) {
}
