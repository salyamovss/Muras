package com.library.muras.catalog.dto.requests;

import jakarta.validation.constraints.Size;

// причина необязательна: суперадмин может снять материал без объяснений
public record UnpublishRequest(
        @Size(max = 2000)
        String reason
) {
}
