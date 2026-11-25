package com.library.muras.catalog.event;

import com.library.muras.catalog.enums.ReviewDecision;
import com.library.muras.catalog.enums.ReviewRequestType;

import java.util.UUID;

// PENDING значит, что запрос только что создан админом
public record MaterialReviewEvent(UUID materialId, UUID requestId, ReviewRequestType type,
                                  ReviewDecision decision, String comment) {
}
