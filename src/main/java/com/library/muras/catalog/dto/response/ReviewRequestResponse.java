package com.library.muras.catalog.dto.response;

import com.library.muras.catalog.enums.ReviewDecision;
import com.library.muras.catalog.enums.ReviewRequestType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ReviewRequestResponse(
        UUID id,
        UUID materialId,
        ReviewRequestType requestType,
        UUID requestedById,
        String requestedByUsername,
        String requestedByName,
        String requestReason,
        ReviewDecision decision,
        UUID decidedById,
        String decidedByUsername,
        String decidedByName,
        String decisionComment,
        Instant requestedAt,
        Instant decidedAt,
        List<ReviewRemarkResponse> remarks
) {
}
