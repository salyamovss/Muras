package com.library.muras.catalog.dto.response;

import java.util.List;
import java.util.UUID;

public record SearchSuggestionsResponse(
        List<MaterialSuggestion> materials,
        List<CategorySuggestion> categories,
        List<String> authors
) {

    public static SearchSuggestionsResponse empty() {
        return new SearchSuggestionsResponse(List.of(), List.of(), List.of());
    }

    public record MaterialSuggestion(String slug, String title, String materialTypeCode,
                                     String authorName, String yearOrPeriod) {
    }

    public record CategorySuggestion(UUID id, String slug, String name) {
    }
}
