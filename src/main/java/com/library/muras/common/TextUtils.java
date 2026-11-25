package com.library.muras.common;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class TextUtils {

    private TextUtils() {
    }

    public static Map<String, String> trimValues(Map<String, String> values) {
        Map<String, String> result = new HashMap<>();
        values.forEach((key, value) -> result.put(key, value.trim()));
        return result;
    }

    // шаблон для LIKE "содержит"; пустой поиск находит всё
    public static String containsPattern(String search) {
        if (search == null || search.isBlank()) {
            return "%";
        }
        String escaped = search.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
