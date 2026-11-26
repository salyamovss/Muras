package com.library.muras.catalog.dto.response;

import com.library.muras.catalog.enums.FileRole;
import com.library.muras.catalog.enums.MaterialStatus;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record StorageUsageResponse(
        Disk disk,
        long filesBytes,
        long filesCount,
        long deletedMaterialsBytes,
        Long databaseBytes,
        List<TypeUsage> byType,
        List<LargeFile> largestFiles
) {

    // disk == null, если путь недоступен (например, том не примонтирован)
    public record Disk(long totalBytes, long usedBytes, long freeBytes, boolean lowSpace) {
    }

    public record TypeUsage(String type, long bytes, long count) {
    }

    public record LargeFile(
            UUID fileId,
            UUID materialId,
            Map<String, String> materialTitles,
            MaterialStatus materialStatus,
            boolean materialDeleted,
            String fileName,
            String contentType,
            FileRole fileRole,
            long sizeBytes,
            Instant createdAt
    ) {
    }
}
