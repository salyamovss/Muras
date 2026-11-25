package com.library.muras.catalog.dto.response;

import java.util.List;
import java.util.UUID;

public record BulkSubmitResponse(List<UUID> submitted, List<Failure> failed) {

    public record Failure(UUID materialId, String message) {
    }
}
