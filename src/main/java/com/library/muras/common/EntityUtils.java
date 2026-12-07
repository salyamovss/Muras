package com.library.muras.common;

import com.library.muras.catalog.exception.ErrorCode;
import com.library.muras.catalog.exception.NotFoundException;

import java.util.List;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class EntityUtils {

    private EntityUtils() {
    }

    public static <T> Set<T> findAllByIdsOrThrow(
            Set<UUID> ids,
            Function<Collection<UUID>, List<T>> finder,
            Function<T, UUID> idExtractor,
            String entityName,
            ErrorCode code
    ) {
        if (ids == null || ids.isEmpty()) {
            return new HashSet<>();
        }

        List<T> foundEntities = finder.apply(ids);

        if (foundEntities.size() != ids.size()) {
            Set<UUID> foundIds = foundEntities.stream()
                    .map(idExtractor)
                    .collect(Collectors.toSet());

            Set<UUID> missingIds = new HashSet<>(ids);
            missingIds.removeAll(foundIds);

            throw new NotFoundException(code,
                    entityName + " not found: " + missingIds
            );
        }

        return new HashSet<>(foundEntities);
    }
}