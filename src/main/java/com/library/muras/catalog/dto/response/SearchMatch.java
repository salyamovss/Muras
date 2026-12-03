package com.library.muras.catalog.dto.response;

import java.util.List;

// fields: где нашлись слова запроса (title, author, source, ...), snippet: кусок описания, слова отмечены ⟦ ⟧
public record SearchMatch(List<String> fields, String snippet) {
}
