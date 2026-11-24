package com.library.muras.catalog.dto.response;

import com.library.muras.catalog.enums.ReviewDecision;
import com.library.muras.catalog.enums.ReviewRequestType;

import java.time.Instant;
import java.util.UUID;

public record ReviewRequestResponse(
        UUID id,
        UUID materialId,
        ReviewRequestType requestType,
        UUID requestedById,
        String requestedByUsername,
        String requestReason,
        ReviewDecision decision,
        UUID decidedById,
        String decidedByUsername,
        String decisionComment,
        Instant requestedAt,
        Instant decidedAt
) {
}