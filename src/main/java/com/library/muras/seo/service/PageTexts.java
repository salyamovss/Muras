package com.library.muras.seo.service;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

// названия и описания обычных страниц сайта для поисковиков, на трёх языках
@Component
public class PageTexts {

    public record Text(String title, String description) {
        Text with(String name) {
            return new Text(title.replace("%s", name), description.replace("%s", name));
        }
    }

    private final Map<String, Map<String, Text>> texts;

    public PageTexts() throws IOException {
        try (InputStream file = new ClassPathResource("seo/pages.json").getInputStream()) {
            texts = JsonMapper.builder().build().readValue(file, new TypeReference<>() {
            });
        }
    }

    // null, если такой страницы нет
    public Text find(String page, String language) {
        Map<String, Text> byLanguage = texts.get(page);
        return byLanguage == null ? null : byLanguage.get(language);
    }

    public Set<String> paths() {
        return texts.keySet().stream().filter(key -> key.startsWith("/"))
                .collect(Collectors.toCollection(TreeSet::new));
    }
}
