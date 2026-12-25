package com.library.muras.notification.dto.response;

import com.library.muras.notification.entity.NotificationType;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        NotificationType type,
        UUID materialId,
        String materialTitle,
        String topicName,
        String actorName,
        String comment,
        Instant createdAt,
        boolean read
) {
}
