package com.library.muras.catalog.dto.response;

import com.library.muras.catalog.exception.ErrorCode;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record BulkSubmitResponse(List<UUID> submitted, List<Failure> failed) {

    public record Failure(UUID materialId, ErrorCode code, String message, Map<String, Object> params) {
    }
}
