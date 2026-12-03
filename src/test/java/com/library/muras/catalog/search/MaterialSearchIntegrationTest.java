package com.library.muras.catalog.search;

import com.library.muras.catalog.dto.response.SearchMatch;
import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.MaterialTranslationRepository;
import com.library.muras.catalog.specification.MaterialSpecification;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

// поиск работает на функциях PostgreSQL, поэтому проверяется на настоящей базе (нужен Docker)
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
class MaterialSearchIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired MaterialRepository materialRepository;
    @Autowired MaterialTranslationRepository translationRepository;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void seed() {
        jdbc.update("""
                INSERT INTO categories (id, slug) VALUES ('20000000-0000-4000-8000-000000000001', 'history');
                INSERT INTO category_translations VALUES
                  ('20000000-0000-4000-8000-000000000001', 'ky', 'Тарых'),
                  ('20000000-0000-4000-8000-000000000001', 'ru', 'История'),
                  ('20000000-0000-4000-8000-000000000001', 'en', 'History');
                """);
        material("manas", "PUBLISHED", "PDF", "KGZ", "XIX век", 3,
                "Манас эпосу", "Эпос Манас", "The Manas epic",
                "Героический эпос кыргызского народа о богатырях", "Саякбай Каралаев");
        material("songs", "PUBLISHED", "AUDIO", "KAZ", "1950", 1,
                "Казак ырлары", "Казахские песни", "Kazakh songs",
                "Народные песни, в одной упоминается Манас", "Неизвестен");
        material("draft", "DRAFT", "PDF", "KGZ", "2000", 0,
                "Манас долбоору", "Черновик Манас", "Manas draft", "", null);
        jdbc.update("INSERT INTO material_categories SELECT id, '20000000-0000-4000-8000-000000000001' "
                + "FROM materials WHERE slug = 'songs'");
    }

    @Test
    void publicSearchSkipsUnpublished() {
        assertThat(publicSearch("манас")).containsExactlyInAnyOrder("manas", "songs");
    }

    @Test
    void ranksTitleMatchesFirst() {
        assertThat(publicSearch("манас")).first().isEqualTo("manas");
    }

    @Test
    void matchesWordPrefix() {
        assertThat(publicSearch("кара")).containsExactly("manas");
    }

    @Test
    void matchesWordFormsInRussianAndEnglish() {
        assertThat(publicSearch("богатыри")).containsExactly("manas");
        assertThat(publicSearch("songs")).containsExactly("songs");
        assertThat(publicSearch("song")).containsExactly("songs");
    }

    @Test
    void toleratesTypos() {
        assertThat(publicSearch("каралаэв")).containsExactly("manas");
    }

    @Test
    void searchesCategoryCountryAndPeriod() {
        assertThat(publicSearch("тарых")).containsExactly("songs");
        // "kyrgyzstan" содержит название языка оригинала "Kyrgyz", но страна совпадает только у manas
        assertThat(publicSearch("kyrgyzstan").getFirst()).isEqualTo("manas");
        assertThat(publicSearch("1950")).containsExactly("songs");
    }

    @Test
    void anyWordIsEnoughAndFullMatchesComeFirst() {
        assertThat(publicSearch("эпос каралаев").getFirst()).isEqualTo("manas");
        assertThat(publicSearch("эпос неизвестен")).containsExactlyInAnyOrder("manas", "songs");
        assertThat(publicSearch("сымбат?ю каралаев")).containsExactly("manas");
    }

    @Test
    void findsWordInsideLongerQueryWord() {
        jdbc.update("UPDATE material_translations SET rights_holder = 'Айдар' "
                + "WHERE language_code = 'ru' AND material_id = (SELECT id FROM materials WHERE slug = 'songs')");

        assertThat(publicSearch("айдарали")).containsExactly("songs");
        assertThat(publicSearch("скгкгкгайдарцук")).containsExactly("songs");
        assertThat(hits("songs", "айдарали")).containsExactly("rightsHolder");
        assertThat(publicSearch("эпосы")).containsExactly("manas");
    }

    @Test
    void findsAcrossLatinAndCyrillic() {
        jdbc.update("UPDATE material_translations SET rights_holder = 'Айдар' "
                + "WHERE language_code = 'ru' AND material_id = (SELECT id FROM materials WHERE slug = 'songs')");

        assertThat(publicSearch("aidar")).containsExactly("songs");
        assertThat(publicSearch("karalaev")).containsExactly("manas");
        assertThat(hits("songs", "aidar")).containsExactly("rightsHolder");
    }

    @Test
    void findsPartOfWord() {
        assertThat(publicSearch("лаев")).containsExactly("manas");
        assertThat(publicSearch("огатыр")).containsExactly("manas");
    }

    @Test
    void combinesWithFilters() {
        Specification<Material> spec = MaterialSpecification.isPublished()
                .and(MaterialSpecification.matchesSearch("манас"))
                .and(MaterialSpecification.hasMaterialTypeCode("AUDIO"));

        assertThat(materialRepository.findAll(spec)).extracting(Material::getSlug).containsExactly("songs");
    }

    @Test
    void filtersBySeveralValuesInGroup() {
        Specification<Material> both = MaterialSpecification.isPublished()
                .and(MaterialSpecification.hasMaterialTypeCodes(List.of("PDF", "AUDIO")));
        assertThat(materialRepository.findAll(both)).extracting(Material::getSlug)
                .containsExactlyInAnyOrder("manas", "songs");

        Specification<Material> pdfOnly = MaterialSpecification.isPublished()
                .and(MaterialSpecification.hasMaterialTypeCodes(List.of("PDF")));
        assertThat(materialRepository.findAll(pdfOnly)).extracting(Material::getSlug).containsExactly("manas");

        List<java.util.UUID> categories = jdbc.queryForList("SELECT id FROM categories", java.util.UUID.class);
        Specification<Material> byCategories = MaterialSpecification.isPublished()
                .and(MaterialSpecification.hasCategoryIds(categories));
        assertThat(materialRepository.findAll(byCategories)).extracting(Material::getSlug).containsExactly("songs");
    }

    @Test
    void indexFollowsChanges() {
        jdbc.update("UPDATE material_translations SET title = 'Жамгыр' "
                + "WHERE language_code = 'ky' AND material_id = (SELECT id FROM materials WHERE slug = 'songs')");
        jdbc.update("UPDATE category_translations SET name = 'Тарыхый' WHERE language_code = 'ky'");

        assertThat(publicSearch("жамгыр")).containsExactly("songs");
        assertThat(publicSearch("тарыхый")).containsExactly("songs");
    }

    @Test
    void searchesSourceAndRightsHolder() {
        jdbc.update("UPDATE material_translations SET source = 'Фонд Айтматова', rights_holder = 'Кыргызфильм' "
                + "WHERE language_code = 'ru' AND material_id = (SELECT id FROM materials WHERE slug = 'songs')");

        assertThat(publicSearch("айтматова")).containsExactly("songs");
        assertThat(publicSearch("кыргызфильм").getFirst()).isEqualTo("songs");
        assertThat(publicSearch("кыргызфильм?ю").getFirst()).isEqualTo("songs");
        assertThat(publicSearch("кыргызфильмю").getFirst()).isEqualTo("songs");
    }

    @Test
    void searchesMaterialTypeName() {
        assertThat(publicSearch("аудио")).containsExactly("songs");
    }

    @Test
    void showsWhereSearchMatched() {
        jdbc.update("UPDATE material_translations SET rights_holder = 'Айдар' "
                + "WHERE material_id = (SELECT id FROM materials WHERE slug = 'manas')");

        assertThat(hits("manas", "айдар")).containsExactly("rightsHolder");
        assertThat(hits("manas", "каралаев")).containsExactly("author");
        assertThat(hits("manas", "богатырях")).containsExactly("description");
        assertThat(hits("songs", "история")).containsExactly("category");

        assertThat(match("manas", "богатыр").snippet()).contains("⟦богатырях⟧");
        assertThat(match("manas", "айдар").snippet()).isNull();
    }

    @Test
    void findsAuthorsOfPublishedMaterials() {
        assertThat(translationRepository.findPublishedAuthors("ru", "%кар%", "кар", 3))
                .containsExactly("Саякбай Каралаев");
        assertThat(translationRepository.findPublishedAuthors("ru", "%каралаэв%", "каралаэв", 3))
                .containsExactly("Саякбай Каралаев");
    }

    @Test
    void listsAuthorsWithCountsAndCountry() {
        var all = translationRepository.findPublicAuthors("ru", "", "", PageRequest.of(0, 10));
        assertThat(all.getTotalElements()).isEqualTo(2);
        assertThat(all.getContent()).extracting(MaterialTranslationRepository.AuthorRow::getName)
                .containsExactly("Неизвестен", "Саякбай Каралаев");
        assertThat(all.getContent().get(1).getMaterialsCount()).isEqualTo(1);
        assertThat(all.getContent().get(1).getCountryCode()).isEqualTo("KGZ");

        assertThat(translationRepository.findPublicAuthors("ru", "%кара%", "", PageRequest.of(0, 10)).getContent())
                .extracting(MaterialTranslationRepository.AuthorRow::getName).containsExactly("Саякбай Каралаев");
        assertThat(translationRepository.findPublicAuthors("ru", "", "Н", PageRequest.of(0, 10)).getContent())
                .extracting(MaterialTranslationRepository.AuthorRow::getName).containsExactly("Неизвестен");
        assertThat(translationRepository.findAuthorLetters("ru")).containsExactly("Н", "С");
    }

    @Test
    void draftWithoutCountryIsSavedAndIndexed() {
        jdbc.update("""
                INSERT INTO materials (id, slug, original_language_code, material_status, created_at, created_by_user_id)
                VALUES (gen_random_uuid(), 'no-country', 'ky', 'DRAFT', now(), (SELECT id FROM users LIMIT 1))
                """);
        jdbc.update("""
                INSERT INTO material_translations (id, material_id, language_code, title, created_at)
                SELECT gen_random_uuid(), id, 'ru', 'Черновик без страны', now() FROM materials WHERE slug = 'no-country'
                """);

        Integer indexed = jdbc.queryForObject("""
                SELECT count(*) FROM material_search s JOIN materials m ON m.id = s.material_id
                WHERE m.slug = 'no-country' AND s.document IS NOT NULL
                """, Integer.class);
        assertThat(indexed).isEqualTo(1);
    }

    @Test
    void starterCategoriesHaveAllLanguages() {
        Integer names = jdbc.queryForObject("""
                SELECT count(*) FROM category_translations ct JOIN categories c ON c.id = ct.category_id
                WHERE c.slug IN ('ornaments', 'traditional-crafts', 'oral-tradition', 'music',
                                 'felt-craft', 'traditional-knowledge')
                """, Integer.class);
        assertThat(names).isEqualTo(18);
    }

    private List<String> hits(String slug, String search) {
        return match(slug, search).fields();
    }

    private SearchMatch match(String slug, String search) {
        UUID id = jdbc.queryForObject("SELECT id FROM materials WHERE slug = ?", UUID.class, slug);
        return new SearchMatchFinder(new NamedParameterJdbcTemplate(jdbc)).find(List.of(id), search, "ru").get(id);
    }

    private List<String> publicSearch(String search) {
        Specification<Material> spec = MaterialSpecification.isPublished()
                .and(MaterialSpecification.matchesSearch(search))
                .and(MaterialSpecification.orderByRelevance(search, "publishedAt"));
        return materialRepository.findAll(spec, PageRequest.of(0, 10)).map(Material::getSlug).getContent();
    }

    private void material(String slug, String status, String type, String country, String period, int daysAgo,
                          String titleKy, String titleRu, String titleEn, String descriptionRu, String author) {
        jdbc.update("""
                INSERT INTO materials (id, slug, material_type_id, original_language_code, material_status,
                                       published_at, created_at, country_id, created_by_user_id, year_or_period)
                SELECT gen_random_uuid(), ?, t.id, 'ky', ?, now() - make_interval(days => ?), now(), c.id,
                       (SELECT id FROM users LIMIT 1), ?
                FROM material_types t, countries c
                WHERE t.code = ? AND c.code = ?
                """, slug, status, daysAgo, period, type, country);
        String sql = """
                INSERT INTO material_translations (id, material_id, language_code, title, description,
                                                   author_name, created_at)
                SELECT gen_random_uuid(), id, ?, ?, ?, ?, now() FROM materials WHERE slug = ?
                """;
        jdbc.update(sql, "ky", titleKy, null, author, slug);
        jdbc.update(sql, "ru", titleRu, descriptionRu, author, slug);
        jdbc.update(sql, "en", titleEn, null, author, slug);
    }
}
