package com.library.muras.catalog.dto.response;

import com.library.muras.catalog.enums.TopicRequestStatus;

import java.time.Instant;
import java.util.UUID;

public record TopicRequestResponse(
        UUID id,
        String name,
        String language,
        String comment,
        TopicRequestStatus status,
        String requestedBy,
        UUID materialId,
        String materialTitle,
        Instant createdAt
) {
}
