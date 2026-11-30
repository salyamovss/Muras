package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.requests.RecommendationsRequest;
import com.library.muras.catalog.entity.RecommendedMaterial;
import com.library.muras.catalog.mapper.MaterialMapper;
import com.library.muras.catalog.mapper.PublicMaterialMapper;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.RecommendedMaterialRepository;
import com.library.muras.catalog.service.impl.RecommendationServiceImpl;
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

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class RecommendationIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired RecommendedMaterialRepository recommendedRepository;
    @Autowired MaterialRepository materialRepository;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager transactionManager;

    @Test
    void newOrderReplacesOldOne() {
        UUID a = material("a");
        UUID b = material("b");
        UUID c = material("c");
        RecommendationServiceImpl service = new RecommendationServiceImpl(recommendedRepository,
                materialRepository, mock(MaterialMapper.class), mock(PublicMaterialMapper.class));
        TransactionTemplate tx = new TransactionTemplate(transactionManager);

        tx.executeWithoutResult(s -> service.replace(new RecommendationsRequest(List.of(a, b, c))));
        tx.executeWithoutResult(s -> service.replace(new RecommendationsRequest(List.of(c, a, b))));

        List<UUID> order = tx.execute(s -> recommendedRepository.findAllByOrderByPositionAsc().stream()
                .map(RecommendedMaterial::getMaterial).map(m -> m.getId()).toList());
        assertThat(order).containsExactly(c, a, b);
    }

    private UUID material(String slug) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO materials (id, slug, original_language_code, material_status, created_at,
                                       created_by_user_id, enabled, published_at)
                VALUES (?, ?, 'ky', 'PUBLISHED', now(), (SELECT id FROM users LIMIT 1), true, now())
                """, id, slug);
        return id;
    }
}
