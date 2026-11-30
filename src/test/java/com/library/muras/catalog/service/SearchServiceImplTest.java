package com.library.muras.catalog.service;

import com.library.muras.catalog.entity.Category;
import com.library.muras.catalog.repository.CategoryRepository;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.MaterialTranslationRepository;
import com.library.muras.catalog.service.impl.SearchServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SearchServiceImplTest {

    @Mock MaterialRepository materialRepository;
    @Mock MaterialTranslationRepository translationRepository;
    @Mock CategoryRepository categoryRepository;
    @InjectMocks SearchServiceImpl service;

    @Test
    void tooShortQueryReturnsNothing() {
        var result = service.suggest(" a ", "ru");

        assertThat(result.materials()).isEmpty();
        verifyNoInteractions(materialRepository, translationRepository, categoryRepository);
    }

    @Test
    @SuppressWarnings("unchecked")
    void suggestsCategoriesInRequestedLanguage() {
        when(materialRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(Page.empty());
        when(translationRepository.findPublishedAuthors(eq("ky"), any(), eq("тар"), anyInt())).thenReturn(List.of());
        when(categoryRepository.findByVisibleTrueOrderBySlug()).thenReturn(List.of(
                category("history", Map.of("ky", "Тарых", "ru", "История", "en", "History")),
                category("epos", Map.of("ky", "Эпос", "ru", "Эпос", "en", "Epic"))));

        var result = service.suggest("Тар", "ky");

        assertThat(result.categories()).singleElement()
                .satisfies(c -> assertThat(c.name()).isEqualTo("Тарых"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void unknownLanguageFallsBackToRussian() {
        when(materialRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(Page.empty());
        when(translationRepository.findPublishedAuthors(eq("ru"), any(), any(), anyInt())).thenReturn(List.of());
        when(categoryRepository.findByVisibleTrueOrderBySlug()).thenReturn(List.of());

        assertThat(service.suggest("история", "de").authors()).isEmpty();
    }

    private Category category(String slug, Map<String, String> names) {
        return new Category(UUID.randomUUID(), slug, new HashMap<>(names), new HashMap<>(), null, null, true, new HashSet<>());
    }
}
