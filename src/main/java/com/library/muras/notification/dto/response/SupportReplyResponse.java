package com.library.muras.notification.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SupportReplyResponse(
        UUID id,
        String subject,
        String text,
        List<String> attachmentNames,
        String sentBy,
        Instant sentAt
) {
}
