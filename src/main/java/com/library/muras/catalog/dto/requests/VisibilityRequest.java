package com.library.muras.catalog.dto.requests;

import jakarta.validation.constraints.NotNull;

public record VisibilityRequest(@NotNull Boolean visible) {
}
