package com.library.muras.notification.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

// Текст страницы на одном языке. blocks - именованные куски страницы «Поддержать проект»
public record SitePageContent(
        @Size(max = 300) String title,
        @Size(max = 2000) String lead,
        @Valid @Size(max = 30) List<Section> sections,
        @Size(max = 20) Map<@Size(max = 50) String, @Size(max = 2000) String> blocks
) {
    public record Section(
            @Size(max = 300) String title,
            @Size(max = 10000) String text
    ) {
    }
}
