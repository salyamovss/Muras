package com.library.muras.catalog.service.impl;

import com.library.muras.catalog.config.TranslationProperties;
import com.library.muras.catalog.dto.requests.TranslateRequest;
import com.library.muras.catalog.dto.response.TranslateResponse;
import com.library.muras.catalog.exception.TranslationUnavailableException;
import com.library.muras.catalog.exception.TranslationUnavailableException.Reason;
import com.library.muras.catalog.service.TranslationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class GoogleTranslationService implements TranslationService {

    // ограничения Google на один запрос: до 128 строк, лучше не больше ~30 тыс. символов
    private static final int MAX_SEGMENTS = 128;
    private static final int MAX_CHARS = 25_000;

    private final TranslationProperties properties;
    private final RestClient restClient;

    public GoogleTranslationService(TranslationProperties properties) {
        this.properties = properties;
        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(properties.timeoutSeconds()));
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
    }

    @Override
    public boolean isEnabled() {
        return properties.enabled();
    }

    @Override
    public TranslateResponse translate(TranslateRequest request) {
        if (!isEnabled()) {
            throw new TranslationUnavailableException(Reason.NOT_CONFIGURED, "TRANSLATION_API_KEY is not set on the server");
        }

        List<String> fields = new ArrayList<>();
        List<String> texts = new ArrayList<>();
        request.texts().forEach((field, text) -> {
            if (text != null && !text.isBlank()) {
                fields.add(field);
                texts.add(text);
            }
        });

        String source = blankToNull(request.sourceLanguage());
        Map<String, Map<String, String>> result = new LinkedHashMap<>();
        for (String target : request.targetLanguages().stream().distinct().toList()) {
            Map<String, String> translated = new LinkedHashMap<>();
            if (!texts.isEmpty()) {
                List<String> values = target.equals(source) ? texts : translateAll(texts, source, target);
                for (int i = 0; i < fields.size(); i++) {
                    translated.put(fields.get(i), values.get(i));
                }
            }
            result.put(target, translated);
        }
        return new TranslateResponse(result);
    }

    private List<String> translateAll(List<String> texts, String source, String target) {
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
        Map<String, Object> body = new HashMap<>();
        body.put("q", texts);
        body.put("target", target);
        body.put("format", "text");
        if (source != null) {
            body.put("source", source);
        }

        try {
            GoogleResponse response = restClient.post()
                    .uri(properties.url() + "?key={key}", properties.apiKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(GoogleResponse.class);
            if (response == null || response.data() == null || response.data().translations() == null
                    || response.data().translations().size() != texts.size()) {
                throw new TranslationUnavailableException(Reason.UNAVAILABLE, "Unexpected answer from the translation service");
            }
            return response.data().translations().stream().map(GoogleTranslation::translatedText).toList();
        } catch (HttpClientErrorException e) {
            // язык оригинала, которого Google не знает: пусть определит сам
            if (e.getStatusCode().value() == 400 && source != null) {
                return call(texts, null, target);
            }
            String message = googleMessage(e);
            log.warn("Translation request rejected ({}): {}", e.getStatusCode().value(), message);
            throw new TranslationUnavailableException(Reason.REJECTED, message, e);
        } catch (RestClientException e) {
            log.warn("Translation service call failed: {}", e.getMessage());
            throw new TranslationUnavailableException(Reason.UNAVAILABLE, "Translation service is unavailable", e);
        }
    }

    // Google объясняет причину в error.message: ключ неверный, API не включён, нет billing и т.д.
    private static String googleMessage(HttpClientErrorException e) {
        try {
            GoogleErrorResponse body = e.getResponseBodyAs(GoogleErrorResponse.class);
            if (body != null && body.error() != null && body.error().message() != null) {
                return body.error().message();
            }
        } catch (RuntimeException ignored) {
            // тело не JSON, хватит статуса
        }
        return "Translation service answered " + e.getStatusCode().value();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    record GoogleResponse(GoogleData data) {
    }

    record GoogleData(List<GoogleTranslation> translations) {
    }

    record GoogleTranslation(String translatedText) {
    }

    record GoogleErrorResponse(GoogleError error) {
    }

    record GoogleError(String message) {
    }
}
