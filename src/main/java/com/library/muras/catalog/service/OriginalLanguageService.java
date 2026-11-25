package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.requests.OriginalLanguageCreateRequest;
import com.library.muras.catalog.dto.requests.OriginalLanguageRequest;
import com.library.muras.catalog.dto.requests.OriginalLanguageUpdateRequest;
import com.library.muras.catalog.dto.response.OriginalLanguageResponse;

import java.util.List;
import java.util.Set;

public interface OriginalLanguageService {
    // основные языки сайта: у каждого материала есть версии на них.
    // Если язык оригинала один из них, отдельная версия оригинала не нужна.
    Set<String> MAIN_LANGUAGES = Set.of("ky", "ru", "en");

    static boolean isMain(String code) {
        return code != null && MAIN_LANGUAGES.contains(code);
    }

    List<OriginalLanguageResponse> getAll();
    OriginalLanguageResponse create(OriginalLanguageCreateRequest request);
    OriginalLanguageResponse update(String code, OriginalLanguageUpdateRequest request);
    void delete(String code);
    void requestLanguage(OriginalLanguageRequest request);
}
