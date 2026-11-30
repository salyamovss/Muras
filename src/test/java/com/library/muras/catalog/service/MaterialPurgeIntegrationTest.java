package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.response.PurgeResponse;
import com.library.muras.common.storage.FileStorage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class MaterialPurgeIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager transactionManager;

    @Test
    void removesMaterialWithEverythingAndThenItsFiles() {
        FileStorage storage = mock(FileStorage.class);
        MaterialPurgeService service = new MaterialPurgeService(jdbc, storage);
        UUID keep = material("keep", true);
        UUID gone = material("gone", false);
        jdbc.update("""
                INSERT INTO review_requests (id, material_id, request_type, decision, requested_by_user_id, requested_at)
                VALUES (gen_random_uuid(), ?, 'PUBLISH', 'APPROVED', (SELECT id FROM users LIMIT 1), now())
                """, gone);
        jdbc.update("INSERT INTO recommended_materials (id, material_id, position) VALUES (gen_random_uuid(), ?, 0)",
                gone);
        jdbc.update("""
                INSERT INTO notifications (id, user_id, type, material_id)
                VALUES (gen_random_uuid(), (SELECT id FROM users LIMIT 1), 'PUBLISHED', ?)
                """, gone);

        PurgeResponse result = new TransactionTemplate(transactionManager).execute(s -> service.purgeDeleted());

        assertThat(result).isEqualTo(new PurgeResponse(1, 1, 500));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM materials", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM materials WHERE id = ?", Integer.class, keep))
                .isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM notifications WHERE material_id IS NULL", Integer.class))
                .isEqualTo(1);
        verify(storage).delete("gone/file.pdf");
        verify(storage, never()).delete("keep/file.pdf");
    }

    private UUID material(String slug, boolean enabled) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO materials (id, slug, original_language_code, material_status, created_at,
                                       created_by_user_id, enabled)
                VALUES (?, ?, 'ky', 'PUBLISHED', now(), (SELECT id FROM users LIMIT 1), ?)
                """, id, slug, enabled);
        jdbc.update("""
                INSERT INTO material_translations (id, material_id, language_code, title, created_at)
                VALUES (gen_random_uuid(), ?, 'ru', ?, now())
                """, id, slug);
        jdbc.update("""
                INSERT INTO material_files (id, material_id, storage_key, original_file_name, content_type,
                                            size_bytes, file_role, created_at)
                VALUES (gen_random_uuid(), ?, ?, 'file.pdf', 'application/pdf', 500, 'PRIMARY', now())
                """, id, slug + "/file.pdf");
        return id;
    }
}
