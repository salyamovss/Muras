package com.library.muras.catalog.repository;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

// сколько материалов ссылается на запись справочника
public interface UsageCount<K> {
    K getId();

    long getTotal();

    static <K> Map<K, Long> toMap(List<UsageCount<K>> rows) {
        return rows.stream().collect(Collectors.toMap(UsageCount::getId, UsageCount::getTotal));
    }
}
