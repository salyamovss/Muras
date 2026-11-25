package com.library.muras.catalog.dto.response;

import com.library.muras.catalog.enums.MaterialStatus;
import com.library.muras.catalog.enums.ReviewDecision;
import com.library.muras.catalog.enums.ReviewRequestType;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

// строка списков «Мои запросы» и «Запросы на публикацию»
public record ReviewRequestListItem(
        UUID id,
        UUID materialId,
        Map<String, String> materialTitles,
        String materialTypeCode,
        MaterialStatus materialStatus,
        ReviewRequestType requestType,
        ReviewDecision decision,
        UUID requestedById,
        String requestedByName,
        String requestReason,
        String decidedByName,
        String decisionComment,
        int remarksCount,
        Instant requestedAt,
        Instant decidedAt
) {
}
