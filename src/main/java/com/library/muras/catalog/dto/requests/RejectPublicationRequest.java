package com.library.muras.catalog.dto.requests;

import jakarta.validation.constraints.Size;

// причина необязательна, если к версиям уже оставлены замечания
public record RejectPublicationRequest(
        @Size(max = 2000)
        String reason
) {
}
