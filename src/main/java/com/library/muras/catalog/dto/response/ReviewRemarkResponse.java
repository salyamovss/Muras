package com.library.muras.catalog.dto.response;

import java.time.Instant;
import java.util.UUID;

public record ReviewRemarkResponse(
        UUID id,
        UUID reviewRequestId,
        String versionCode,
        String text,
        UUID createdById,
        String createdByName,
        Instant createdAt
) {
}
