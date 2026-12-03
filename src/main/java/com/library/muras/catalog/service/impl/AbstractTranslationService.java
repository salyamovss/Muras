package com.library.muras.catalog.service.impl;

import com.library.muras.catalog.dto.requests.TranslateRequest;
import com.library.muras.catalog.dto.response.TranslateResponse;
import com.library.muras.catalog.service.TranslationService;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Общая часть: пустые поля пропускаются, тот же язык копируется без запроса
abstract class AbstractTranslationService implements TranslationService {

    // список переводов в том же порядке, что и texts
    protected abstract List<String> translateTexts(List<String> texts, String source, String target);

    protected void checkConfigured() {
    }

    @Override
    public TranslateResponse translate(TranslateRequest request) {
        checkConfigured();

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
                List<String> values = target.equals(source) ? texts : translateTexts(texts, source, target);
                for (int i = 0; i < fields.size(); i++) {
                    translated.put(fields.get(i), values.get(i));
                }
            }
            result.put(target, translated);
        }
        return new TranslateResponse(result);
    }

    // JDK HttpClient: HttpURLConnection теряет тело ответа 401, а в нём причина ошибки
    protected static RestClient restClient(int timeoutSeconds) {
        var httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        var requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(timeoutSeconds));
        return RestClient.builder().requestFactory(requestFactory).build();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
