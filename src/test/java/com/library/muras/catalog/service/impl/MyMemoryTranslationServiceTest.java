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
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MyMemoryTranslationServiceTest {

    private HttpServer server;
    private final List<Map<String, String>> requests = new CopyOnWriteArrayList<>();
    // по параметрам запроса возвращает JSON ответа
    private Function<Map<String, String>, String> answer;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/get", exchange -> {
            Map<String, String> params = new HashMap<>();
            for (String pair : exchange.getRequestURI().getRawQuery().split("&")) {
                String[] kv = pair.split("=", 2);
                params.put(kv[0], URLDecoder.decode(kv[1], StandardCharsets.UTF_8));
            }
            requests.add(params);
            byte[] bytes = answer.apply(params).getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private MyMemoryTranslationService service(String email) {
        String url = "http://127.0.0.1:" + server.getAddress().getPort();
        return new MyMemoryTranslationService(new TranslationProperties("mymemory", email, null, null, url, null, 5));
    }

    private static String ok(String text) {
        return "{\"responseData\":{\"translatedText\":\"" + text + "\"},\"responseStatus\":200,\"responseDetails\":\"\"}";
    }

    private static Map<String, String> texts(String... pairs) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put(pairs[i], pairs[i + 1]);
        }
        return map;
    }

    @Test
    void translatesWithoutKey() {
        answer = params -> ok("[" + params.get("langpair") + "] " + params.get("q"));

        TranslateResponse response = service("admin@example.com").translate(new TranslateRequest(
                "en", List.of("ky", "ru"), texts("title", "Manas & Semetey", "keywords", "")));

        assertThat(response.translations().get("ky")).containsEntry("title", "[en|ky] Manas & Semetey")
                .doesNotContainKey("keywords");
        assertThat(response.translations().get("ru")).containsEntry("title", "[en|ru] Manas & Semetey");
        assertThat(requests).allSatisfy(params -> assertThat(params).containsEntry("de", "admin@example.com"));
    }

    @Test
    void longTextIsSentInPiecesAndKeepsParagraphs() {
        answer = params -> ok("x");
        String sentence = "Манас - кыргыз элинин баатырдык эпосу. ";
        String longParagraph = sentence.repeat(40).trim();

        TranslateResponse response = service(null).translate(new TranslateRequest(
                "ky", List.of("en"), texts("description", longParagraph + "\n\nSecond paragraph.")));

        assertThat(requests).allSatisfy(params ->
                assertThat(params.get("q").getBytes(StandardCharsets.UTF_8).length)
                        .isLessThanOrEqualTo(MyMemoryTranslationService.MAX_BYTES));
        assertThat(requests.size()).isGreaterThan(3);
        assertThat(response.translations().get("en").get("description")).endsWith("\n\nx");
    }

    @Test
    void splitKeepsEveryWord() {
        String text = ("word ".repeat(300) + "a".repeat(600)).trim();

        List<String> chunks = MyMemoryTranslationService.split(text);

        assertThat(chunks).allSatisfy(chunk ->
                assertThat(chunk.getBytes(StandardCharsets.UTF_8).length)
                        .isLessThanOrEqualTo(MyMemoryTranslationService.MAX_BYTES));
        assertThat(String.join(" ", chunks).replace(" ", "")).isEqualTo(text.replace(" ", ""));
    }

    @Test
    void unknownSourceLanguageIsReported() {
        answer = params -> "{\"responseData\":{\"translatedText\":null},\"responseStatus\":\"403\","
                + "\"responseDetails\":\"'KZ' IS AN INVALID SOURCE LANGUAGE\"}";

        assertThatThrownBy(() -> service(null).translate(
                new TranslateRequest("kz", List.of("ru"), texts("title", "Халық ертегілері"))))
                .isInstanceOf(TranslationUnavailableException.class)
                .hasMessageContaining("'kz'")
                .extracting("reason").isEqualTo(TranslationUnavailableException.Reason.UNSUPPORTED_LANGUAGE);
        assertThat(requests).noneSatisfy(params -> assertThat(params.get("langpair")).startsWith("Autodetect"));
    }

    @Test
    void usedUpLimitIsReported() {
        answer = params -> "{\"responseData\":{\"translatedText\":\"MYMEMORY WARNING: YOU USED ALL AVAILABLE FREE "
                + "TRANSLATIONS FOR TODAY\"},\"responseStatus\":429,\"quotaFinished\":true}";

        assertThatThrownBy(() -> service(null).translate(
                new TranslateRequest("en", List.of("ky"), texts("title", "Manas"))))
                .isInstanceOf(TranslationUnavailableException.class)
                .hasMessageContaining("daily limit");
    }

    @Test
    void htmlEntitiesAreDecoded() {
        answer = params -> ok("Manas&#39;s epic");

        TranslateResponse response = service(null).translate(
                new TranslateRequest("ky", List.of("en"), texts("title", "Манас")));

        assertThat(response.translations().get("en")).containsEntry("title", "Manas's epic");
    }
}
