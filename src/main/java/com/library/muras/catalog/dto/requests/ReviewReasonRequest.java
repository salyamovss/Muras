package com.library.muras.catalog.dto.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// причина: отказ в публикации, запрос на удаление, отказ в удалении
public record ReviewReasonRequest(
        @NotBlank
        @Size(max = 2000)
        String reason
) {
}