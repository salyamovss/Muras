package com.library.muras.catalog.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

// Microsoft Azure Translator. Без ключа перевод выключен, форма пишет об этом админу
@ConfigurationProperties(prefix = "muras.translation")
public record TranslationProperties(
        String apiKey,
        String region,
        @DefaultValue("https://api.cognitive.microsofttranslator.com") String url,
        @DefaultValue("20") int timeoutSeconds
) {
    public boolean enabled() {
        return apiKey != null && !apiKey.isBlank();
    }
}
