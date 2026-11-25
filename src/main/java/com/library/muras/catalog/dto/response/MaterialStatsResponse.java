package com.library.muras.catalog.dto.response;

import com.library.muras.catalog.enums.MaterialStatus;

import java.util.Map;

// счётчики для «Обзора»: у админа свои материалы, у суперадмина все
public record MaterialStatsResponse(Map<MaterialStatus, Long> byStatus, long total) {
}
