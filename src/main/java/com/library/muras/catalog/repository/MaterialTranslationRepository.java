package com.library.muras.catalog.repository;

import com.library.muras.catalog.entity.MaterialTranslation;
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
}