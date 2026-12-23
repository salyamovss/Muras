package com.library.muras.seo.service;

import com.library.muras.catalog.dto.response.PublicCountryResponse;
import com.library.muras.catalog.dto.response.PublicMaterialResponse;
import com.library.muras.catalog.dto.response.PublicTranslationResponse;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.service.CountryService;
import com.library.muras.catalog.service.MaterialQueryService;
import com.library.muras.catalog.service.OriginalLanguageService;
import com.library.muras.notification.dto.SitePageContent;
import com.library.muras.notification.dto.SitePageTexts;
import com.library.muras.notification.service.SitePageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.util.HtmlUtils;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

// Теги для <head> страницы сайта. nginx вставляет их в index.html, чтобы поисковик
// видел название и описание страницы ещё до запуска скриптов.
@Service
@RequiredArgsConstructor
public class PageHeadService {

    static final List<String> LANGUAGES = List.of("ky", "ru", "en");

    private static final String SITE_NAME = "Aigine Heritage";
    private static final String DEFAULT_LANGUAGE = "ru";
    private static final int MAX_DESCRIPTION = 200;
    private static final Set<String> EDITABLE_PAGES = Set.of("/about", "/contacts", "/support", "/terms");

    private final MaterialQueryService materialService;
    private final CountryService countryService;
    private final SitePageService sitePageService;
    private final PageTexts texts;

    private record Head(String title, String description, List<String> languages, boolean indexed) {
    }

    // uri - адрес, который открыл посетитель, вместе с параметрами
    public String render(String uri, String baseUrl) {
        String path = "";
        String language = DEFAULT_LANGUAGE;
        try {
            UriComponents parsed = UriComponentsBuilder.fromUriString(uri).build();
            path = normalize(parsed.getPath());
            String requested = parsed.getQueryParams().getFirst("lang");
            language = OriginalLanguageService.isMain(requested) ? requested : DEFAULT_LANGUAGE;
        } catch (IllegalArgumentException e) {
            // кривой адрес: такой страницы нет
        }
        return html(resolve(path, language), baseUrl + path);
    }

    private Head resolve(String path, String language) {
        try {
            if (path.startsWith("/materials/")) {
                return material(name(path), language);
            }
            if (path.startsWith("/countries/")) {
                return country(name(path), language);
            }
            if (path.startsWith("/authors/")) {
                PageTexts.Text text = texts.find("author", language).with(name(path));
                // имя автора на каждом языке своё, поэтому и адреса разные
                return new Head(text.title(), text.description(), List.of(), true);
            }
            if (path.equals("/admin") || path.startsWith("/admin/")) {
                return new Head(null, null, List.of(), false);
            }
            if (path.startsWith("/")) {
                PageTexts.Text text = texts.find(path, language);
                if (text != null) {
                    return page(path, language, text);
                }
            }
        } catch (NotFoundException | IllegalArgumentException e) {
            // ниже вернётся «Страница не найдена»
        }
        return new Head(texts.find("notFound", language).title(), null, List.of(), false);
    }

    private Head page(String path, String language, PageTexts.Text text) {
        String title = text.title();
        String description = text.description();
        if (EDITABLE_PAGES.contains(path)) {
            SitePageContent saved = byLanguage(sitePageService.get(path.substring(1)), language);
            if (saved != null) {
                title = StringUtils.hasText(saved.title()) ? saved.title() : title;
                description = StringUtils.hasText(saved.lead()) ? saved.lead() : description;
            }
        }
        return new Head(title, description, LANGUAGES, true);
    }

    private Head country(String code, String language) {
        PublicCountryResponse country = countryService.getVisible().stream()
                .filter(c -> c.code().toLowerCase().equals(code))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Country not found: " + code));
        String name = Stream.of(language, "ru", "ky", "en")
                .map(country.names()::get)
                .filter(StringUtils::hasText)
                .findFirst()
                .orElse(country.code());
        PageTexts.Text text = texts.find("country", language).with(name);
        return new Head(text.title(), text.description(), LANGUAGES, true);
    }

    private Head material(String slug, String language) {
        PublicMaterialResponse material = materialService.getPublicMaterialBySlug(slug);
        // тот же порядок замены языков, что и на странице материала
        PublicTranslationResponse translation = Stream.of(language, "ru", "ky", "en")
                .flatMap(code -> material.translations().stream().filter(t -> code.equals(t.languageCode())))
                .findFirst()
                .orElse(null);
        List<String> languages = LANGUAGES.stream()
                .filter(code -> material.translations().stream().anyMatch(t -> code.equals(t.languageCode())))
                .toList();
        if (translation == null) {
            return new Head(material.originalTitle(), material.originalDescription(), languages, true);
        }
        String description = translation.description();
        if (!StringUtils.hasText(description)) {
            description = Stream.of(translation.authorName(), translation.placeOfOrigin(), material.yearOrPeriod())
                    .filter(StringUtils::hasText)
                    .collect(Collectors.joining(", "));
        }
        return new Head(translation.title(), description, languages, true);
    }

    private static String html(Head head, String url) {
        StringBuilder html = new StringBuilder();
        String title = StringUtils.hasText(head.title()) ? head.title() + " | " + SITE_NAME : SITE_NAME;
        html.append("<title>").append(escape(title)).append("</title>\n");
        if (StringUtils.hasText(head.description())) {
            html.append("<meta name=\"description\" content=\"")
                    .append(escape(shorten(head.description()))).append("\" />\n");
        }
        if (!head.indexed()) {
            html.append("<meta name=\"robots\" content=\"noindex\" />\n");
        }
        if (!head.languages().isEmpty()) {
            head.languages().forEach(code -> alternate(html, code, url + "?lang=" + code));
            alternate(html, "x-default", url);
        }
        return html.toString();
    }

    private static void alternate(StringBuilder html, String language, String url) {
        html.append("<link rel=\"alternate\" hreflang=\"").append(language)
                .append("\" href=\"").append(escape(url)).append("\" />\n");
    }

    private static String shorten(String text) {
        String line = text.strip().replaceAll("\\s+", " ");
        if (line.length() <= MAX_DESCRIPTION) {
            return line;
        }
        int space = line.lastIndexOf(' ', MAX_DESCRIPTION);
        return line.substring(0, space > 0 ? space : MAX_DESCRIPTION) + "…";
    }

    private static String escape(String text) {
        return HtmlUtils.htmlEscape(text, StandardCharsets.UTF_8.name());
    }

    private static String normalize(String path) {
        String value = Objects.requireNonNullElse(path, "/");
        return value.length() > 1 && value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }

    // последняя часть адреса: /materials/{slug}
    private static String name(String path) {
        String name = path.substring(path.indexOf('/', 1) + 1);
        if (name.contains("/")) {
            throw new IllegalArgumentException("Unknown path: " + path);
        }
        return UriUtils.decode(name, StandardCharsets.UTF_8);
    }

    private static SitePageContent byLanguage(SitePageTexts texts, String language) {
        return switch (language) {
            case "ky" -> texts.ky();
            case "en" -> texts.en();
            default -> texts.ru();
        };
    }
}
