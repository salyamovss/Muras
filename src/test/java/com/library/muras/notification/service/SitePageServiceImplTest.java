package com.library.muras.notification.service;

import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.notification.dto.SitePageContent;
import com.library.muras.notification.dto.SitePageTexts;
import com.library.muras.notification.entity.SitePage;
import com.library.muras.notification.repository.SitePageRepository;
import com.library.muras.notification.service.impl.SitePageServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class SitePageServiceImplTest {

    private final SitePageRepository repository = mock(SitePageRepository.class);
    private final Map<SitePage.Key, SitePage> stored = new HashMap<>();
    private final SitePageServiceImpl service = new SitePageServiceImpl(repository);

    @BeforeEach
    void setUp() {
        when(repository.findById(any())).thenAnswer(inv -> Optional.ofNullable(stored.get(inv.<SitePage.Key>getArgument(0))));
        when(repository.save(any())).thenAnswer(inv -> {
            SitePage row = inv.getArgument(0);
            stored.put(new SitePage.Key(row.getPage(), row.getLanguage()), row);
            return row;
        });
        doAnswer(inv -> stored.remove(inv.<SitePage.Key>getArgument(0))).when(repository).deleteById(any());
        when(repository.findAllByPage(anyString())).thenAnswer(inv -> new ArrayList<>(stored.values().stream()
                .filter(row -> row.getPage().equals(inv.getArgument(0)))
                .toList()));
    }

    @Test
    void nothingSavedMeansDefaults() {
        SitePageTexts texts = service.get("about");

        assertThat(texts.ky()).isNull();
        assertThat(texts.ru()).isNull();
        assertThat(texts.en()).isNull();
    }

    @Test
    void savesTrimmedTextAndDropsEmptySections() {
        SitePageContent ru = new SitePageContent(" О нас ", "Мурас", List.of(
                new SitePageContent.Section("Цель", "Собрать\n\nСохранить"),
                new SitePageContent.Section(" ", "")), Map.of("qr", " Отсканируйте ", "eyebrow", " "));

        SitePageTexts saved = service.update("support", new SitePageTexts(null, ru, null));

        assertThat(saved.ru().title()).isEqualTo("О нас");
        assertThat(saved.ru().sections()).hasSize(1);
        assertThat(saved.ru().sections().getFirst().text()).isEqualTo("Собрать\n\nСохранить");
        assertThat(saved.ru().blocks()).containsExactly(Map.entry("qr", "Отсканируйте"));
        assertThat(saved.ky()).isNull();
    }

    @Test
    void emptyTextReturnsToDefault() {
        service.update("terms", new SitePageTexts(null,
                new SitePageContent("Условия", null, List.of(), Map.of()), null));
        service.update("terms", new SitePageTexts(null,
                new SitePageContent(" ", null, List.of(), Map.of()), null));

        assertThat(service.get("terms").ru()).isNull();
    }

    @Test
    void unknownPageIsNotFound() {
        assertThatThrownBy(() -> service.get("secret")).isInstanceOf(NotFoundException.class);
    }
}
