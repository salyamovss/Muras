package com.library.muras.catalog.service.impl;

import com.library.muras.catalog.config.StorageUsageProperties;
import com.library.muras.catalog.dto.response.StorageUsageResponse;
import com.library.muras.catalog.dto.response.StorageUsageResponse.Disk;
import com.library.muras.catalog.dto.response.StorageUsageResponse.LargeFile;
import com.library.muras.catalog.dto.response.StorageUsageResponse.TypeUsage;
import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.entity.MaterialFile;
import com.library.muras.catalog.entity.MaterialTranslation;
import com.library.muras.catalog.enums.MaterialFormat;
import com.library.muras.catalog.repository.ContentTypeUsage;
import com.library.muras.catalog.repository.MaterialFileRepository;
import com.library.muras.catalog.service.StorageUsageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.FileStore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class StorageUsageServiceImpl implements StorageUsageService {

    private static final String OTHER = "OTHER";

    private final MaterialFileRepository fileRepository;
    private final JdbcTemplate jdbcTemplate;
    private final StorageUsageProperties properties;

    @Transactional(readOnly = true)
    @Override
    public StorageUsageResponse getUsage() {
        List<ContentTypeUsage> rows = fileRepository.sumByContentType();
        List<TypeUsage> byType = groupByFormat(rows);
        long filesBytes = byType.stream().mapToLong(TypeUsage::bytes).sum();
        long filesCount = byType.stream().mapToLong(TypeUsage::count).sum();

        List<LargeFile> largest = fileRepository
                .findLargest(PageRequest.of(0, properties.largestFilesLimit())).stream()
                .map(StorageUsageServiceImpl::toLargeFile)
                .toList();

        return new StorageUsageResponse(disk(), filesBytes, filesCount,
                fileRepository.sumOfDeletedMaterials(), databaseSize(), byType, largest);
    }

    private static List<TypeUsage> groupByFormat(List<ContentTypeUsage> rows) {
        Map<String, long[]> totals = new LinkedHashMap<>();
        for (MaterialFormat format : MaterialFormat.values()) {
            totals.put(format.name(), new long[2]);
        }
        totals.put(OTHER, new long[2]);
        for (ContentTypeUsage row : rows) {
            String type = MaterialFormat.fromContentType(row.getContentType()).map(Enum::name).orElse(OTHER);
            long[] sum = totals.get(type);
            sum[0] += row.getBytes();
            sum[1] += row.getTotal();
        }
        return totals.entrySet().stream()
                .map(e -> new TypeUsage(e.getKey(), e.getValue()[0], e.getValue()[1]))
                .sorted(Comparator.comparingLong(TypeUsage::bytes).reversed())
                .toList();
    }

    private Disk disk() {
        try {
            FileStore store = Files.getFileStore(Path.of(properties.diskPath()));
            long free = store.getUsableSpace();
            long used = store.getTotalSpace() - store.getUnallocatedSpace();
            // часть диска зарезервирована системой и приложению недоступна, как и в df её не считаем
            long total = used + free;
            boolean low = total > 0 && free * 100 < total * properties.lowSpacePercent();
            return new Disk(total, used, free, low);
        } catch (IOException | RuntimeException e) {
            log.warn("Cannot read disk usage for {}: {}", properties.diskPath(), e.getMessage());
            return null;
        }
    }

    private Long databaseSize() {
        try {
            return jdbcTemplate.queryForObject("select pg_database_size(current_database())", Long.class);
        } catch (DataAccessException e) {
            log.warn("Cannot read database size: {}", e.getMessage());
            return null;
        }
    }

    private static LargeFile toLargeFile(MaterialFile file) {
        Material material = file.getMaterial();
        Map<String, String> titles = material.getTranslations().stream()
                .collect(Collectors.toMap(t -> t.getLanguage().getCode(), MaterialTranslation::getTitle));
        return new LargeFile(file.getId(), material.getId(), titles, material.getMaterialStatus(),
                !material.isEnabled(), file.getOriginalFileName(), file.getContentType(), file.getFileRole(),
                file.getSizeBytes(), file.getCreatedAt());
    }
}
