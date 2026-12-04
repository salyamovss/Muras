package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.response.PurgeResponse;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.common.storage.FileStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// окончательное удаление материалов из раздела «Хранилище», чтобы освободить место.
// Записи удаляются в базе, файлы из хранилища удаляются после коммита.
@Slf4j
@Service
@RequiredArgsConstructor
public class MaterialPurgeService {

    private static final List<String> DEPENDENT_TABLES = List.of(
            "review_requests", "material_files", "material_categories", "material_authors", "material_translations");

    private final JdbcTemplate jdbc;
    private final FileStorage fileStorage;

    @Transactional
    public PurgeResponse purge(UUID materialId) {
        Integer exists = jdbc.queryForObject("SELECT count(*) FROM materials WHERE id = ?", Integer.class, materialId);
        if (exists == null || exists == 0) {
            throw new NotFoundException("Material Not Found: " + materialId);
        }
        return purgeAll(List.of(materialId));
    }

    @Transactional
    public PurgeResponse purge(List<UUID> materialIds) {
        return purgeAll(materialIds);
    }

    @Transactional
    public PurgeResponse purgeDeleted() {
        return purgeAll(jdbc.queryForList("SELECT id FROM materials WHERE enabled = false", UUID.class));
    }

    private PurgeResponse purgeAll(List<UUID> ids) {
        List<String> keys = new ArrayList<>();
        long bytes = 0;
        for (UUID id : ids) {
            for (var row : jdbc.queryForList(
                    "SELECT storage_key, size_bytes FROM material_files WHERE material_id = ?", id)) {
                keys.add((String) row.get("storage_key"));
                Number size = (Number) row.get("size_bytes");
                bytes += size == null ? 0 : size.longValue();
            }
            for (String table : DEPENDENT_TABLES) {
                jdbc.update("DELETE FROM " + table + " WHERE material_id = ?", id);
            }
            jdbc.update("DELETE FROM materials WHERE id = ?", id);
        }
        deleteFilesAfterCommit(keys);
        return new PurgeResponse(ids.size(), keys.size(), bytes);
    }

    private void deleteFilesAfterCommit(List<String> keys) {
        if (keys.isEmpty()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                for (String key : keys) {
                    try {
                        fileStorage.delete(key);
                    } catch (RuntimeException e) {
                        log.warn("Could not delete {} from storage", key, e);
                    }
                }
            }
        });
    }
}
