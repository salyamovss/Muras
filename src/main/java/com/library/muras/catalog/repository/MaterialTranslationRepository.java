package com.library.muras.catalog.repository;

import com.library.muras.catalog.entity.MaterialTranslation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface MaterialTranslationRepository extends JpaRepository<MaterialTranslation, UUID> {

    boolean existsByMaterialIdAndLanguageCode(UUID materialId, String languageCode);

    List<MaterialTranslation> findAllByMaterialId(UUID materialId);

    // авторы опубликованных материалов: точное вхождение или похожее написание
    @Query(value = """
            select t.author_name
            from material_translations t
            join materials m on m.id = t.material_id
            where m.enabled
              and m.material_status in ('PUBLISHED', 'DELETE_REQUESTED')
              and t.language_code = :lang
              and t.author_name is not null
              and (lower(t.author_name) like :pattern escape '\\'
                   or word_similarity(:words, lower(t.author_name)) >= 0.5)
            group by t.author_name
            order by max(word_similarity(:words, lower(t.author_name))) desc, t.author_name
            limit :limit
            """, nativeQuery = true)
    List<String> findPublishedAuthors(@Param("lang") String lang, @Param("pattern") String pattern,
                                      @Param("words") String words, @Param("limit") int limit);

    interface AuthorRow {
        String getName();
        long getMaterialsCount();
        String getCountryCode();
    }

    // страница "Авторы": имя, число материалов и страна, которая встречается у автора чаще всего
    @Query(value = """
            select trim(t.author_name) as name,
                   count(*) as materialsCount,
                   mode() within group (order by c.code) as countryCode
            from material_translations t
            join materials m on m.id = t.material_id
            left join countries c on c.id = m.country_id
            where m.enabled
              and m.material_status in ('PUBLISHED', 'DELETE_REQUESTED')
              and t.language_code = :lang
              and trim(coalesce(t.author_name, '')) <> ''
              and (:pattern = '' or lower(t.author_name) like :pattern escape '\\')
              and (:letter = '' or upper(left(trim(t.author_name), 1)) = :letter)
            group by trim(t.author_name)
            order by lower(trim(t.author_name))
            """,
            countQuery = """
            select count(distinct trim(t.author_name))
            from material_translations t
            join materials m on m.id = t.material_id
            where m.enabled
              and m.material_status in ('PUBLISHED', 'DELETE_REQUESTED')
              and t.language_code = :lang
              and trim(coalesce(t.author_name, '')) <> ''
              and (:pattern = '' or lower(t.author_name) like :pattern escape '\\')
              and (:letter = '' or upper(left(trim(t.author_name), 1)) = :letter)
            """,
            nativeQuery = true)
    Page<AuthorRow> findPublicAuthors(@Param("lang") String lang, @Param("pattern") String pattern,
                                      @Param("letter") String letter, Pageable pageable);

    @Query(value = """
            select distinct upper(left(trim(t.author_name), 1))
            from material_translations t
            join materials m on m.id = t.material_id
            where m.enabled
              and m.material_status in ('PUBLISHED', 'DELETE_REQUESTED')
              and t.language_code = :lang
              and trim(coalesce(t.author_name, '')) <> ''
            order by 1
            """, nativeQuery = true)
    List<String> findAuthorLetters(@Param("lang") String lang);
}
