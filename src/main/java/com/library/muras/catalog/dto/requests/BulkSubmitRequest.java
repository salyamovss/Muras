package com.library.muras.catalog.dto.requests;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record BulkSubmitRequest(
        @NotEmpty
        @Size(max = 100)
        List<@NotNull UUID> materialIds
) {
}
