package com.library.muras.catalog.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

// provider: mymemory (бесплатно, без ключа) или azure (нужны apiKey и region).
// email для MyMemory необязателен, с ним дневной лимит больше
@ConfigurationProperties(prefix = "muras.translation")
public record TranslationProperties(
        @DefaultValue("mymemory") String provider,
        String email,
        String apiKey,
        String region,
        @DefaultValue("https://api.mymemory.translated.net") String myMemoryUrl,
        @DefaultValue("https://api.cognitive.microsofttranslator.com") String azureUrl,
        @DefaultValue("20") int timeoutSeconds
) {
    public boolean hasApiKey() {
        return apiKey != null && !apiKey.isBlank();
    }
}
