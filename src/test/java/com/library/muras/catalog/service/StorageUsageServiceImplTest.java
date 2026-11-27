package com.library.muras.catalog.service;

import com.library.muras.catalog.config.StorageUsageProperties;
import com.library.muras.catalog.dto.response.StorageUsageResponse;
import com.library.muras.catalog.dto.response.StorageUsageResponse.TypeUsage;
import com.library.muras.catalog.entity.Language;
import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.entity.MaterialFile;
import com.library.muras.catalog.entity.MaterialTranslation;
import com.library.muras.catalog.enums.FileRole;
import com.library.muras.catalog.repository.ContentTypeUsage;
import com.library.muras.catalog.repository.MaterialFileRepository;
import com.library.muras.catalog.service.impl.StorageUsageServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StorageUsageServiceImplTest {

    private final MaterialFileRepository files = mock(MaterialFileRepository.class);
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);

    private StorageUsageServiceImpl service(String diskPath) {
        return new StorageUsageServiceImpl(files, jdbc, new StorageUsageProperties(diskPath, 10, 20));
    }

    private static ContentTypeUsage row(String contentType, long bytes, long total) {
        return new ContentTypeUsage() {
            public String getContentType() { return contentType; }
            public long getBytes() { return bytes; }
            public long getTotal() { return total; }
        };
    }

    @Test
    void groupsFilesByFormatAndSortsBySize() {
        when(files.sumByContentType()).thenReturn(List.of(
                row("video/mp4", 3_000, 1),
                row("video/webm", 2_000, 1),
                row("image/png", 50, 3),
                row("application/zip", 10, 1)));
        when(files.findLargest(any())).thenReturn(List.of());
        when(jdbc.queryForObject(anyString(), eq(Long.class))).thenReturn(1_234L);

        StorageUsageResponse usage = service("/").getUsage();

        assertThat(usage.filesBytes()).isEqualTo(5_060);
        assertThat(usage.filesCount()).isEqualTo(6);
        assertThat(usage.databaseBytes()).isEqualTo(1_234L);
        assertThat(usage.byType().get(0)).isEqualTo(new TypeUsage("VIDEO", 5_000, 2));
        assertThat(usage.byType()).contains(new TypeUsage("OTHER", 10, 1), new TypeUsage("PDF", 0, 0));
        assertThat(usage.disk()).isNotNull();
        assertThat(usage.disk().totalBytes()).isPositive();
    }

    @Test
    void missingDiskPathGivesNoDiskInfo() {
        when(files.sumByContentType()).thenReturn(List.of());
        when(files.findLargest(any())).thenReturn(List.of());

        assertThat(service("/no/such/folder").getUsage().disk()).isNull();
    }

    @Test
    void largestFileCarriesMaterialTitles() {
        Language ru = new Language();
        ru.setCode("ru");
        Material material = new Material();
        material.setId(UUID.randomUUID());
        material.setEnabled(false);
        MaterialTranslation translation = new MaterialTranslation();
        translation.setLanguage(ru);
        translation.setTitle("Манас");
        material.getTranslations().add(translation);
        MaterialFile file = new MaterialFile();
        file.setMaterial(material);
        file.setOriginalFileName("manas.mp4");
        file.setContentType("video/mp4");
        file.setSizeBytes(5_000L);
        file.setFileRole(FileRole.PRIMARY);
        when(files.sumByContentType()).thenReturn(List.of());
        when(files.findLargest(any())).thenReturn(List.of(file));

        StorageUsageResponse.LargeFile largest = service("/").getUsage().largestFiles().get(0);

        assertThat(largest.materialTitles()).containsEntry("ru", "Манас");
        assertThat(largest.materialDeleted()).isTrue();
        assertThat(largest.sizeBytes()).isEqualTo(5_000);
    }
}
