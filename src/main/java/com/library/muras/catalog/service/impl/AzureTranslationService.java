package com.library.muras.catalog.service.impl;

import com.library.muras.catalog.config.TranslationProperties;
import com.library.muras.catalog.dto.requests.TranslateRequest;
import com.library.muras.catalog.dto.response.TranslateResponse;
import com.library.muras.catalog.exception.TranslationUnavailableException;
import com.library.muras.catalog.exception.TranslationUnavailableException.Reason;
import com.library.muras.catalog.service.TranslationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class AzureTranslationService implements TranslationService {

    // ограничения Azure на один запрос: до 1000 строк и 50 тыс. символов
    private static final int MAX_SEGMENTS = 1000;
    private static final int MAX_CHARS = 45_000;

    private final TranslationProperties properties;
    private final RestClient restClient;

    public AzureTranslationService(TranslationProperties properties) {
        this.properties = properties;
        // JDK HttpClient: HttpURLConnection теряет тело ответа 401, а в нём причина ошибки
        var httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        var requestFactory = new JdkClientHttpRequestFactory(httpClient);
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
            throw new TranslationUnavailableException(Reason.NOT_CONFIGURED,
                    "TRANSLATION_API_KEY is not set on the server");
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
        String uri = properties.url() + "/translate?api-version=3.0&to={to}" + (source != null ? "&from={from}" : "");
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

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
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
