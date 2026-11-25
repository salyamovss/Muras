package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.requests.OriginalLanguageCreateRequest;
import com.library.muras.catalog.dto.requests.OriginalLanguageRequest;
import com.library.muras.catalog.dto.requests.OriginalLanguageUpdateRequest;
import com.library.muras.catalog.dto.response.OriginalLanguageResponse;
import com.library.muras.catalog.dto.response.PublicReferenceResponse;

import java.util.List;
import java.util.Set;

public interface OriginalLanguageService {
    // основные языки сайта: у каждого материала есть версии на них.
    // Если язык оригинала один из них, отдельная версия оригинала не нужна.
    Set<String> MAIN_LANGUAGES = Set.of("ky", "ru", "en");

    static boolean isMain(String code) {
        return code != null && MAIN_LANGUAGES.contains(code);
    }

    List<OriginalLanguageResponse> search(String search);
    OriginalLanguageResponse getByCode(String code);
    OriginalLanguageResponse create(OriginalLanguageCreateRequest request);
    OriginalLanguageResponse update(String code, OriginalLanguageUpdateRequest request);
    OriginalLanguageResponse setVisible(String code, boolean visible);
    void delete(String code);
    List<PublicReferenceResponse> getVisible();
    void requestLanguage(OriginalLanguageRequest request);
}
