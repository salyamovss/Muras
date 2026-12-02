package com.library.muras.catalog.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

// Google Cloud Translation (Basic, v2). Без ключа перевод выключен, кнопка в форме скрыта
@ConfigurationProperties(prefix = "muras.translation")
public record TranslationProperties(
        String apiKey,
        @DefaultValue("https://translation.googleapis.com/language/translate/v2") String url,
        @DefaultValue("20") int timeoutSeconds
) {
    public boolean enabled() {
        return apiKey != null && !apiKey.isBlank();
    }
}
