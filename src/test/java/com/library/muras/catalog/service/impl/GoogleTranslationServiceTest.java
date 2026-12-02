package com.library.muras.catalog.service.impl;

import com.library.muras.catalog.config.TranslationProperties;
import com.library.muras.catalog.dto.requests.TranslateRequest;
import com.library.muras.catalog.dto.response.TranslateResponse;
import com.library.muras.catalog.exception.TranslationUnavailableException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GoogleTranslationServiceTest {

    private HttpServer server;
    private final List<String> requests = new ArrayList<>();
    private int status = 200;
    private String answer;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/translate", exchange -> {
            requests.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] bytes = answer.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private GoogleTranslationService service(String key) {
        String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/translate";
        return new GoogleTranslationService(new TranslationProperties(key, url, 5));
    }

    private static Map<String, String> texts(String... pairs) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put(pairs[i], pairs[i + 1]);
        }
        return map;
    }

    @Test
    void translatesEveryFieldIntoEachTarget() {
        answer = "{\"data\":{\"translations\":[{\"translatedText\":\"Манас\"},{\"translatedText\":\"Эпос\"}]}}";

        TranslateResponse response = service("key").translate(new TranslateRequest(
                "en", List.of("ky", "ru"), texts("title", "Manas", "description", "Epic", "keywords", " ")));

        assertThat(response.translations()).containsOnlyKeys("ky", "ru");
        assertThat(response.translations().get("ky"))
                .containsEntry("title", "Манас")
                .containsEntry("description", "Эпос")
                .doesNotContainKey("keywords");
        assertThat(requests).hasSize(2);
        assertThat(requests.getFirst()).contains("\"source\":\"en\"").contains("\"target\":\"ky\"");
    }

    @Test
    void sameLanguageIsCopied() {
        answer = "{}";

        TranslateResponse response = service("key").translate(
                new TranslateRequest("ru", List.of("ru"), texts("title", "Манас")));

        assertThat(response.translations().get("ru")).containsEntry("title", "Манас");
        assertThat(requests).isEmpty();
    }

    @Test
    void withoutKeyTranslationIsOff() {
        GoogleTranslationService service = service("");

        assertThat(service.isEnabled()).isFalse();
        assertThatThrownBy(() -> service.translate(new TranslateRequest("en", List.of("ky"), texts("title", "x"))))
                .isInstanceOf(TranslationUnavailableException.class);
    }

    @Test
    void serviceErrorBecomesUnavailable() {
        status = 403;
        answer = "{\"error\":{\"message\":\"API key not valid\"}}";

        assertThatThrownBy(() -> service("bad").translate(
                new TranslateRequest(null, List.of("ky"), texts("title", "x"))))
                .isInstanceOf(TranslationUnavailableException.class)
                .hasMessage("API key not valid");
    }
}
