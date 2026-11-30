package com.library.muras.catalog.dto.requests;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

// порядок в списке = порядок на главной; пустой список возвращает «недавно добавленные»
public record RecommendationsRequest(
        @NotNull
        @Size(max = 24)
        List<@NotNull UUID> materialIds
) {
}
