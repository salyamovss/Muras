package com.library.muras.catalog.service.impl;

import com.library.muras.catalog.config.TranslationProperties;
import com.library.muras.catalog.exception.TranslationUnavailableException;
import com.library.muras.catalog.exception.TranslationUnavailableException.Reason;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.HtmlUtils;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// MyMemory (api.mymemory.translated.net): без ключа и карты. Лимиты: до 500 байт текста в запросе,
// около 5 тыс. символов в день без email и около 50 тыс. с email (TRANSLATION_EMAIL)
@Slf4j
@Service
@ConditionalOnProperty(name = "muras.translation.provider", havingValue = "mymemory", matchIfMissing = true)
public class MyMemoryTranslationService extends AbstractTranslationService {

    static final int MAX_BYTES = 450;
    private static final String AUTODETECT = "Autodetect";

    private final TranslationProperties properties;
    private final RestClient restClient;
    private final ExecutorService executor = Executors.newFixedThreadPool(4);

    public MyMemoryTranslationService(TranslationProperties properties) {
        this.properties = properties;
        this.restClient = restClient(properties.timeoutSeconds());
    }

    @PreDestroy
    void shutdown() {
        executor.shutdownNow();
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    protected List<String> translateTexts(List<String> texts, String source, String target) {
        // абзацы переводятся отдельно, чтобы сохранить переносы строк; длинные режутся на куски
        List<List<List<CompletableFuture<String>>>> pending = new ArrayList<>();
        for (String text : texts) {
            List<List<CompletableFuture<String>>> lines = new ArrayList<>();
            for (String line : text.split("\n", -1)) {
                List<CompletableFuture<String>> parts = new ArrayList<>();
                for (String chunk : split(line.strip())) {
                    parts.add(CompletableFuture.supplyAsync(() -> call(chunk, source, target), executor));
                }
                lines.add(parts);
            }
            pending.add(lines);
        }

        try {
            List<String> out = new ArrayList<>(texts.size());
            for (List<List<CompletableFuture<String>>> lines : pending) {
                List<String> joined = new ArrayList<>();
                for (List<CompletableFuture<String>> parts : lines) {
                    joined.add(String.join(" ", parts.stream().map(CompletableFuture::join).toList()));
                }
                out.add(String.join("\n", joined));
            }
            return out;
        } catch (CompletionException e) {
            pending.forEach(lines -> lines.forEach(parts -> parts.forEach(part -> part.cancel(true))));
            if (e.getCause() instanceof TranslationUnavailableException cause) {
                throw cause;
            }
            throw new TranslationUnavailableException(Reason.UNAVAILABLE, "Translation service is unavailable", e);
        }
    }

    private String call(String text, String source, String target) {
        String pair = (source != null ? source : AUTODETECT) + "|" + target;
        Map<String, String> params = new HashMap<>(Map.of("q", text, "langpair", pair));
        String uri = properties.myMemoryUrl() + "/get?q={q}&langpair={langpair}";
        if (properties.email() != null && !properties.email().isBlank()) {
            params.put("de", properties.email().trim());
            uri += "&de={de}";
        }

        Answer answer;
        try {
            answer = restClient.get().uri(uri, params).retrieve().body(Answer.class);
        } catch (RestClientException e) {
            log.warn("Translation service call failed: {}", e.getMessage());
            throw new TranslationUnavailableException(Reason.UNAVAILABLE, "Translation service is unavailable", e);
        }
        if (answer == null || answer.responseData() == null) {
            throw new TranslationUnavailableException(Reason.UNAVAILABLE, "Unexpected answer from the translation service");
        }

        String status = String.valueOf(answer.responseStatus());
        String translated = answer.responseData().translatedText();
        boolean quota = "429".equals(status) || Boolean.TRUE.equals(answer.quotaFinished())
                || (translated != null && translated.startsWith("MYMEMORY WARNING"));
        if (quota) {
            throw new TranslationUnavailableException(Reason.REJECTED,
                    "The free daily limit of the translation service is used up. Try again tomorrow");
        }
        if (!"200".equals(status) || translated == null) {
            String details = answer.responseDetails() != null ? answer.responseDetails() : "status " + status;
            // неверный код языка (например, kz вместо kk). Автоопределение тут не помогает:
            // казахский или узбекский на кириллице оно принимает за русский
            if (details.toUpperCase().contains("INVALID SOURCE LANGUAGE")) {
                log.warn("Translation service does not know language '{}'", source);
                throw new TranslationUnavailableException(Reason.UNSUPPORTED_LANGUAGE,
                        "The translation service does not know language '" + source + "'");
            }
            log.warn("Translation request rejected ({}): {}", pair, details);
            throw new TranslationUnavailableException(Reason.REJECTED, details);
        }
        return HtmlUtils.htmlUnescape(translated);
    }

    // Режет строку на куски до MAX_BYTES байт: по предложениям, потом по словам
    static List<String> split(String line) {
        List<String> chunks = new ArrayList<>();
        if (line.isEmpty()) {
            return chunks;
        }
        StringBuilder current = new StringBuilder();
        for (String sentence : line.split("(?<=[.!?…;])\\s+")) {
            for (String piece : fit(sentence)) {
                String candidate = current.isEmpty() ? piece : current + " " + piece;
                if (bytes(candidate) <= MAX_BYTES) {
                    current.setLength(0);
                    current.append(candidate);
                } else {
                    chunks.add(current.toString());
                    current.setLength(0);
                    current.append(piece);
                }
            }
        }
        if (!current.isEmpty()) {
            chunks.add(current.toString());
        }
        return chunks;
    }

    // предложение длиннее лимита делится по словам, а слишком длинное слово - по символам
    private static List<String> fit(String sentence) {
        if (bytes(sentence) <= MAX_BYTES) {
            return List.of(sentence);
        }
        List<String> pieces = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : sentence.split("\\s+")) {
            while (bytes(word) > MAX_BYTES) {
                int cut = word.length();
                while (bytes(word.substring(0, cut)) > MAX_BYTES) {
                    cut = word.offsetByCodePoints(cut, -1);
                }
                if (!current.isEmpty()) {
                    pieces.add(current.toString());
                    current.setLength(0);
                }
                pieces.add(word.substring(0, cut));
                word = word.substring(cut);
            }
            String candidate = current.isEmpty() ? word : current + " " + word;
            if (bytes(candidate) <= MAX_BYTES) {
                current.setLength(0);
                current.append(candidate);
            } else {
                pieces.add(current.toString());
                current.setLength(0);
                current.append(word);
            }
        }
        if (!current.isEmpty()) {
            pieces.add(current.toString());
        }
        return pieces;
    }

    private static int bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8).length;
    }

    record Answer(ResponseData responseData, Object responseStatus, String responseDetails, Boolean quotaFinished) {
    }

    record ResponseData(String translatedText) {
    }
}
