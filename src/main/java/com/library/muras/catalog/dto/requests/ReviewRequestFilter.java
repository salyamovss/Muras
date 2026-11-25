package com.library.muras.catalog.dto.requests;

import com.library.muras.catalog.enums.ReviewDecision;
import com.library.muras.catalog.enums.ReviewRequestType;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class ReviewRequestFilter {

    private ReviewRequestType type;

    private ReviewDecision decision;

    // только для суперадмина: запросы конкретного админа
    private UUID requestedById;

    private String materialTypeCode;

    private String search;

    // по умолчанию сначала новые
    private boolean oldestFirst;
}
