package com.library.muras.catalog.repository;

import java.time.Instant;

// одна языковая версия опубликованного материала, для карты сайта
public interface PublishedPage {
    String getSlug();

    String getLanguage();

    Instant getUpdatedAt();
}
