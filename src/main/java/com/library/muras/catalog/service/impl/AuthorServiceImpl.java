package com.library.muras.catalog.service.impl;

import com.library.muras.catalog.dto.response.PublicAuthorResponse;
import com.library.muras.catalog.repository.MaterialTranslationRepository;
import com.library.muras.catalog.service.AuthorService;
import com.library.muras.catalog.service.OriginalLanguageService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthorServiceImpl implements AuthorService {

    private static final String DEFAULT_LANGUAGE = "ru";
    private static final int MAX_PAGE_SIZE = 60;

    private final MaterialTranslationRepository translationRepository;

    @Transactional(readOnly = true)
    @Override
    public Page<PublicAuthorResponse> getPublicAuthors(String lang, String search, String letter, int page, int size) {
        String pattern = search == null || search.isBlank()
                ? ""
                : "%" + escapeLike(search.trim().toLowerCase(Locale.ROOT)) + "%";
        String firstLetter = letter == null || letter.isBlank()
                ? ""
                : letter.trim().substring(0, 1).toUpperCase(Locale.ROOT);
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE));

        return translationRepository.findPublicAuthors(languageOf(lang), pattern, firstLetter, pageable)
                .map(row -> new PublicAuthorResponse(row.getName(), row.getMaterialsCount(), row.getCountryCode()));
    }

    @Transactional(readOnly = true)
    @Override
    public List<String> getLetters(String lang) {
        return translationRepository.findAuthorLetters(languageOf(lang));
    }

    private static String languageOf(String lang) {
        return OriginalLanguageService.isMain(lang) ? lang : DEFAULT_LANGUAGE;
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
