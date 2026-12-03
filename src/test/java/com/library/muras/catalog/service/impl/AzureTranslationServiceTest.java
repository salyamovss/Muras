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

class AzureTranslationServiceTest {

    private HttpServer server;
    private final List<String> queries = new ArrayList<>();
    private final List<String> bodies = new ArrayList<>();
    private final List<String> regions = new ArrayList<>();
    private final List<Integer> statuses = new ArrayList<>();
    private final List<String> answers = new ArrayList<>();

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/translate", exchange -> {
            queries.add(exchange.getRequestURI().getQuery());
            bodies.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            regions.add(exchange.getRequestHeaders().getFirst("Ocp-Apim-Subscription-Region"));
            int status = statuses.isEmpty() ? 200 : statuses.removeFirst();
            byte[] bytes = answers.removeFirst().getBytes(StandardCharsets.UTF_8);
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

    private AzureTranslationService service(String key) {
        String url = "http://127.0.0.1:" + server.getAddress().getPort();
        return new AzureTranslationService(new TranslationProperties("azure", null, key, "westeurope", null, url, 5));
    }

    private static Map<String, String> texts(String... pairs) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put(pairs[i], pairs[i + 1]);
        }
        return map;
    }

    private static String answer(String... texts) {
        List<String> items = new ArrayList<>();
        for (String text : texts) {
            items.add("{\"translations\":[{\"text\":\"" + text + "\",\"to\":\"ky\"}]}");
        }
        return "[" + String.join(",", items) + "]";
    }

    @Test
    void translatesEveryFieldIntoEachTarget() {
        answers.add(answer("Манас", "Эпос"));
        answers.add(answer("Манас", "Эпос"));

        TranslateResponse response = service("key").translate(new TranslateRequest(
                "en", List.of("ky", "ru"), texts("title", "Manas", "description", "Epic", "keywords", " ")));

        assertThat(response.translations()).containsOnlyKeys("ky", "ru");
        assertThat(response.translations().get("ky"))
                .containsEntry("title", "Манас")
                .containsEntry("description", "Эпос")
                .doesNotContainKey("keywords");
        assertThat(queries.getFirst()).contains("to=ky").contains("from=en");
        assertThat(bodies.getFirst()).contains("\"Text\":\"Manas\"");
        assertThat(regions.getFirst()).isEqualTo("westeurope");
    }

    @Test
    void unknownSourceLanguageFallsBackToDetection() {
        statuses.add(400);
        answers.add("{\"error\":{\"code\":400036,\"message\":\"The source language is not valid.\"}}");
        answers.add(answer("Манас"));

        TranslateResponse response = service("key").translate(
                new TranslateRequest("xx", List.of("ky"), texts("title", "Manas")));

        assertThat(response.translations().get("ky")).containsEntry("title", "Манас");
        assertThat(queries.get(1)).doesNotContain("from=");
    }

    @Test
    void sameLanguageIsCopied() {
        TranslateResponse response = service("key").translate(
                new TranslateRequest("ru", List.of("ru"), texts("title", "Манас")));

        assertThat(response.translations().get("ru")).containsEntry("title", "Манас");
        assertThat(queries).isEmpty();
    }

    @Test
    void withoutKeyTranslationIsOff() {
        AzureTranslationService service = service("");

        assertThat(service.isEnabled()).isFalse();
        assertThatThrownBy(() -> service.translate(new TranslateRequest("en", List.of("ky"), texts("title", "x"))))
                .isInstanceOf(TranslationUnavailableException.class);
    }

    @Test
    void serviceErrorKeepsAzureMessage() {
        statuses.add(401);
        answers.add("{\"error\":{\"code\":401000,\"message\":\"The request is not authorized because credentials are missing or invalid.\"}}");

        assertThatThrownBy(() -> service("bad").translate(
                new TranslateRequest(null, List.of("ky"), texts("title", "x"))))
                .isInstanceOf(TranslationUnavailableException.class)
                .hasMessageContaining("credentials are missing or invalid");
    }
}
