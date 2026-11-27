package com.library.muras.catalog.service;

import com.library.muras.catalog.config.StorageUsageProperties;
import com.library.muras.catalog.dto.response.StorageUsageResponse;
import com.library.muras.catalog.repository.MaterialFileRepository;
import com.library.muras.catalog.service.impl.StorageUsageServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
class StorageUsageIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired MaterialFileRepository fileRepository;
    @Autowired JdbcTemplate jdbc;

    @Test
    void countsFilesOfAllMaterialsIncludingDeleted() {
        material("film", true, "Фильм");
        material("old", false, "Старая запись");
        file("film", "film.mp4", "video/mp4", 5_000);
        file("film", "cover.jpg", "image/jpeg", 100);
        file("old", "old.mp3", "audio/mpeg", 700);

        StorageUsageResponse usage = new StorageUsageServiceImpl(fileRepository, jdbc,
                new StorageUsageProperties("/", 10, 2)).getUsage();

        assertThat(usage.filesBytes()).isEqualTo(5_800);
        assertThat(usage.filesCount()).isEqualTo(3);
        assertThat(usage.deletedMaterialsBytes()).isEqualTo(700);
        assertThat(usage.databaseBytes()).isPositive();
        assertThat(usage.byType().get(0)).isEqualTo(new StorageUsageResponse.TypeUsage("VIDEO", 5_000, 1));
        assertThat(usage.largestFiles()).extracting(StorageUsageResponse.LargeFile::fileName)
                .containsExactly("film.mp4", "old.mp3");
        assertThat(usage.largestFiles().get(0).materialTitles()).containsEntry("ru", "Фильм");
        assertThat(usage.largestFiles().get(1).materialDeleted()).isTrue();
    }

    private void material(String slug, boolean enabled, String title) {
        jdbc.update("""
                INSERT INTO materials (id, slug, original_language_code, material_status, created_at,
                                       created_by_user_id, enabled)
                VALUES (gen_random_uuid(), ?, 'ky', 'DRAFT', now(), (SELECT id FROM users LIMIT 1), ?)
                """, slug, enabled);
        jdbc.update("""
                INSERT INTO material_translations (id, material_id, language_code, title, created_at)
                SELECT gen_random_uuid(), id, 'ru', ?, now() FROM materials WHERE slug = ?
                """, title, slug);
    }

    private void file(String slug, String name, String contentType, long size) {
        jdbc.update("""
                INSERT INTO material_files (id, material_id, storage_key, original_file_name, content_type,
                                            size_bytes, file_role, created_at)
                SELECT gen_random_uuid(), id, ?, ?, ?, ?, 'SUPPLEMENTARY', now() FROM materials WHERE slug = ?
                """, slug + "/" + name, name, contentType, size, slug);
    }
}
