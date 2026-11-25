package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.response.SearchSuggestionsResponse;

public interface SearchService {

    // подсказки для поиска в шапке сайта: материалы, категории и авторы
    SearchSuggestionsResponse suggest(String query, String lang);
}
