package com.library.muras.notification.dto;

import jakarta.validation.Valid;

// null на языке - на сайте текст по умолчанию
public record SitePageTexts(
        @Valid SitePageContent ky,
        @Valid SitePageContent ru,
        @Valid SitePageContent en
) {
}
