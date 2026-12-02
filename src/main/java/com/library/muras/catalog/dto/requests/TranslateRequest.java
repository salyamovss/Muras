package com.library.muras.catalog.dto.requests;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

// texts: поле формы -> текст, например {"title": "...", "description": "..."}
public record TranslateRequest(
        @Size(max = 10)
        String sourceLanguage,

        @NotEmpty
        List<@Pattern(regexp = "ky|ru|en", message = "target language must be ky, ru or en") String> targetLanguages,

        @NotEmpty
        @Size(max = 20)
        Map<String, @Size(max = 20000) String> texts
) {
}
