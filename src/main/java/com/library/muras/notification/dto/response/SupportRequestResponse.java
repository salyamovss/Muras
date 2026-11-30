package com.library.muras.notification.dto.response;

import com.library.muras.notification.entity.SupportRequestStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SupportRequestResponse(
        UUID id,
        String name,
        String email,
        String message,
        String language,
        SupportRequestStatus status,
        Instant createdAt,
        Instant processedAt,
        int replyCount,
        List<SupportReplyResponse> replies
) {
}
