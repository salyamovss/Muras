package com.library.muras.catalog.dto.response;

import java.util.Map;

// язык -> поле -> перевод
public record TranslateResponse(Map<String, Map<String, String>> translations) {
}
