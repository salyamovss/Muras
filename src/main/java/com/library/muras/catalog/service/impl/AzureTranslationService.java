package com.library.muras.catalog.service.impl;

import com.library.muras.catalog.config.TranslationProperties;
import com.library.muras.catalog.exception.TranslationUnavailableException;
import com.library.muras.catalog.exception.TranslationUnavailableException.Reason;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@ConditionalOnProperty(name = "muras.translation.provider", havingValue = "azure")
public class AzureTranslationService extends AbstractTranslationService {

    // ограничения Azure на один запрос: до 1000 строк и 50 тыс. символов
    private static final int MAX_SEGMENTS = 1000;
    private static final int MAX_CHARS = 45_000;

    private final TranslationProperties properties;
    private final RestClient restClient;

    public AzureTranslationService(TranslationProperties properties) {
        this.properties = properties;
        this.restClient = restClient(properties.timeoutSeconds());
    }

    @Override
    public boolean isEnabled() {
        return properties.hasApiKey();
    }

    @Override
    protected void checkConfigured() {
        if (!isEnabled()) {
            throw new TranslationUnavailableException(Reason.NOT_CONFIGURED,
                    "TRANSLATION_API_KEY is not set on the server");
        }
    }

    @Override
    protected List<String> translateTexts(List<String> texts, String source, String target) {
        List<String> out = new ArrayList<>(texts.size());
        List<String> batch = new ArrayList<>();
        int chars = 0;
        for (String text : texts) {
            if (!batch.isEmpty() && (batch.size() == MAX_SEGMENTS || chars + text.length() > MAX_CHARS)) {
                out.addAll(call(batch, source, target));
                batch = new ArrayList<>();
                chars = 0;
            }
            batch.add(text);
            chars += text.length();
        }
        out.addAll(call(batch, source, target));
        return out;
    }

    private List<String> call(List<String> texts, String source, String target) {
        String uri = properties.azureUrl() + "/translate?api-version=3.0&to={to}" + (source != null ? "&from={from}" : "");
        Map<String, String> params = source != null ? Map.of("to", target, "from", source) : Map.of("to", target);
        List<Map<String, String>> body = texts.stream().map(text -> Map.of("Text", text)).toList();

        try {
            AzureResult[] response = restClient.post()
                    .uri(uri, params)
                    .header("Ocp-Apim-Subscription-Key", properties.apiKey())
                    .headers(headers -> {
                        if (properties.region() != null && !properties.region().isBlank()) {
                            headers.set("Ocp-Apim-Subscription-Region", properties.region().trim());
                        }
                    })
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(AzureResult[].class);
            if (response == null || response.length != texts.size()) {
                throw new TranslationUnavailableException(Reason.UNAVAILABLE,
                        "Unexpected answer from the translation service");
            }
            List<String> out = new ArrayList<>(texts.size());
            for (AzureResult item : response) {
                if (item.translations() == null || item.translations().isEmpty()) {
                    throw new TranslationUnavailableException(Reason.UNAVAILABLE,
                            "Unexpected answer from the translation service");
                }
                out.add(item.translations().getFirst().text());
            }
            return out;
        } catch (HttpClientErrorException e) {
            // язык оригинала, которого Azure не знает: пусть определит сам
            if (e.getStatusCode().value() == 400 && source != null) {
                return call(texts, null, target);
            }
            String message = azureMessage(e);
            log.warn("Translation request rejected ({}): {}", e.getStatusCode().value(), message);
            throw new TranslationUnavailableException(Reason.REJECTED, message, e);
        } catch (RestClientException e) {
            log.warn("Translation service call failed: {}", e.getMessage());
            throw new TranslationUnavailableException(Reason.UNAVAILABLE, "Translation service is unavailable", e);
        }
    }

    // Azure объясняет причину в error.message: неверный ключ или регион, кончился бесплатный лимит и т.д.
    private static String azureMessage(HttpClientErrorException e) {
        try {
            AzureErrorResponse body = e.getResponseBodyAs(AzureErrorResponse.class);
            if (body != null && body.error() != null && body.error().message() != null) {
                return body.error().message();
            }
        } catch (RuntimeException ignored) {
            // тело не JSON, хватит статуса
        }
        return "Translation service answered " + e.getStatusCode().value();
    }

    record AzureResult(List<AzureTranslation> translations) {
    }

    record AzureTranslation(String text, String to) {
    }

    record AzureErrorResponse(AzureError error) {
    }

    record AzureError(Integer code, String message) {
    }
}
