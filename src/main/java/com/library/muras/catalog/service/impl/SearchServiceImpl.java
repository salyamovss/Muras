package com.library.muras.catalog.service.impl;

import com.library.muras.catalog.dto.response.SearchSuggestionsResponse;
import com.library.muras.catalog.dto.response.SearchSuggestionsResponse.CategorySuggestion;
import com.library.muras.catalog.dto.response.SearchSuggestionsResponse.MaterialSuggestion;
import com.library.muras.catalog.entity.Category;
import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.entity.MaterialTranslation;
import com.library.muras.catalog.repository.CategoryRepository;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.MaterialTranslationRepository;
import com.library.muras.catalog.search.SearchQuery;
import com.library.muras.catalog.service.OriginalLanguageService;
import com.library.muras.catalog.service.SearchService;
import com.library.muras.catalog.specification.MaterialSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SearchServiceImpl implements SearchService {

    private static final String DEFAULT_LANGUAGE = "ru";
    private static final int MIN_QUERY_LENGTH = 2;
    private static final int MATERIALS_LIMIT = 6;
    private static final int CATEGORIES_LIMIT = 3;
    private static final int AUTHORS_LIMIT = 3;

    private final MaterialRepository materialRepository;
    private final MaterialTranslationRepository translationRepository;
    private final CategoryRepository categoryRepository;

    @Transactional(readOnly = true)
    @Override
    public SearchSuggestionsResponse suggest(String query, String lang) {
        SearchQuery searchQuery = SearchQuery.parse(query);
        if (searchQuery.text().length() < MIN_QUERY_LENGTH) {
            return SearchSuggestionsResponse.empty();
        }
        String language = OriginalLanguageService.isMain(lang) ? lang : DEFAULT_LANGUAGE;

        List<MaterialSuggestion> materials = materialRepository.findAll(
                        MaterialSpecification.isPublished()
                                .and(MaterialSpecification.matchesSearch(query))
                                .and(MaterialSpecification.orderByRelevance(query, "publishedAt")),
                        PageRequest.of(0, MATERIALS_LIMIT))
                .stream()
                .map(material -> toSuggestion(material, language))
                .toList();

        List<String> authors = translationRepository.findPublishedAuthors(
                language, "%" + escapeLike(searchQuery.text()) + "%", searchQuery.text(), AUTHORS_LIMIT);

        return new SearchSuggestionsResponse(materials, findCategories(searchQuery, language), authors);
    }

    // категорий немного, поэтому они фильтруются в памяти
    private List<CategorySuggestion> findCategories(SearchQuery searchQuery, String language) {
        return categoryRepository.findByVisibleTrueOrderBySlug().stream()
                .map(category -> new CategorySuggestion(category.getId(), category.getSlug(), nameOf(category, language)))
                .filter(category -> category.name() != null)
                .filter(category -> containsAll(category.name(), searchQuery.words()))
                .limit(CATEGORIES_LIMIT)
                .toList();
    }

    private MaterialSuggestion toSuggestion(Material material, String language) {
        Optional<MaterialTranslation> translation = translationIn(material, language)
                .or(() -> translationIn(material, DEFAULT_LANGUAGE))
                .or(() -> material.getTranslations().stream().findFirst());
        return new MaterialSuggestion(
                material.getSlug(),
                translation.map(MaterialTranslation::getTitle).orElse(material.getOriginalTitle()),
                material.getMaterialType() == null ? null : material.getMaterialType().getCode(),
                translation.map(MaterialTranslation::getAuthorName).orElse(null),
                material.getYearOrPeriod());
    }

    private Optional<MaterialTranslation> translationIn(Material material, String language) {
        return material.getTranslations().stream()
                .filter(t -> language.equals(t.getLanguage().getCode()))
                .findFirst();
    }

    private String nameOf(Category category, String language) {
        String name = category.getNames().get(language);
        return name != null ? name : category.getNames().values().stream()
                .filter(Objects::nonNull)
                .min(Comparator.naturalOrder())
                .orElse(null);
    }

    private boolean containsAll(String name, List<String> words) {
        String lower = name.toLowerCase(Locale.ROOT);
        return words.stream().allMatch(lower::contains);
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
