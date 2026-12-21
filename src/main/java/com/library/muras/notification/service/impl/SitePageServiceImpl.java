package com.library.muras.notification.service.impl;

import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.notification.dto.SitePageContent;
import com.library.muras.notification.dto.SitePageTexts;
import com.library.muras.notification.entity.SitePage;
import com.library.muras.notification.repository.SitePageRepository;
import com.library.muras.notification.service.SitePageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class SitePageServiceImpl implements SitePageService {

    private static final Set<String> PAGES = Set.of("about", "terms", "contacts", "support");
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private final SitePageRepository repository;

    @Override
    @Transactional(readOnly = true)
    public SitePageTexts get(String page) {
        check(page);
        Map<String, SitePageContent> stored = new HashMap<>();
        for (SitePage row : repository.findAllByPage(page)) {
            stored.put(row.getLanguage(), MAPPER.readValue(row.getContent(), SitePageContent.class));
        }
        return new SitePageTexts(stored.get("ky"), stored.get("ru"), stored.get("en"));
    }

    @Override
    @Transactional
    public SitePageTexts update(String page, SitePageTexts texts) {
        check(page);
        save(page, "ky", texts.ky());
        save(page, "ru", texts.ru());
        save(page, "en", texts.en());
        return get(page);
    }

    private void save(String page, String language, SitePageContent content) {
        SitePage.Key key = new SitePage.Key(page, language);
        SitePageContent cleaned = clean(content);
        if (cleaned == null) {
            repository.deleteById(key);
            return;
        }
        SitePage row = repository.findById(key).orElseGet(() -> new SitePage(page, language));
        row.setContent(MAPPER.writeValueAsString(cleaned));
        row.setUpdatedAt(Instant.now());
        repository.save(row);
    }

    // пустые поля и разделы выкидываются; совсем пустой текст = вернуть текст по умолчанию
    private static SitePageContent clean(SitePageContent content) {
        if (content == null) {
            return null;
        }
        List<SitePageContent.Section> sections = content.sections() == null ? List.of() : content.sections().stream()
                .filter(Objects::nonNull)
                .map(s -> new SitePageContent.Section(trim(s.title()), trim(s.text())))
                .filter(s -> s.title() != null || s.text() != null)
                .toList();
        Map<String, String> blocks = new HashMap<>();
        if (content.blocks() != null) {
            content.blocks().forEach((name, value) -> {
                String text = trim(value);
                if (name != null && text != null) {
                    blocks.put(name, text);
                }
            });
        }
        String title = trim(content.title());
        String lead = trim(content.lead());
        if (title == null && lead == null && sections.isEmpty() && blocks.isEmpty()) {
            return null;
        }
        return new SitePageContent(title, lead, sections, blocks);
    }

    private static String trim(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private static void check(String page) {
        if (!PAGES.contains(page)) {
            throw new NotFoundException("Page not found: " + page);
        }
    }
}
