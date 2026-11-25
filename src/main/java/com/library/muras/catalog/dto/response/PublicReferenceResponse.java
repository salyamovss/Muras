package com.library.muras.catalog.dto.response;

import java.util.Map;

// язык оригинала или тип материала на сайте: код и название на трёх языках
public record PublicReferenceResponse(String code, Map<String, String> names) {
}
