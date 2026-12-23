package com.library.muras.catalog.repository;

import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.enums.MaterialStatus;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface MaterialRepository extends JpaRepository<Material, UUID>, JpaSpecificationExecutor<Material> {

    boolean existsBySlug(String slug);

    boolean existsByCategories_Id(UUID categoryId);

    boolean existsByOriginalLanguageCode(String originalLanguageCode);

    @Modifying
    @Query("update Material m set m.originalLanguageCode = :to where m.originalLanguageCode = :from")
    int changeOriginalLanguageCode(@Param("from") String from, @Param("to") String to);

    boolean existsByCountry_Id(UUID countryId);

    // счётчики для справочников, удалённые материалы не считаем
    @Query("select m.country.id as id, count(m) as total from Material m " +
            "where m.enabled = true and m.country is not null group by m.country.id")
    List<UsageCount<UUID>> countByCountry();

    @Query("select c.id as id, count(m) as total from Material m join m.categories c " +
            "where m.enabled = true group by c.id")
    List<UsageCount<UUID>> countByCategory();

    @Query("select m.originalLanguageCode as id, count(m) as total from Material m " +
            "where m.enabled = true group by m.originalLanguageCode")
    List<UsageCount<String>> countByOriginalLanguage();

    @Query("select m.materialType.code as id, count(m) as total from Material m " +
            "where m.enabled = true group by m.materialType.code")
    List<UsageCount<String>> countByMaterialType();

    long countByCountry_IdAndEnabledTrue(UUID countryId);

    long countByCategories_IdAndEnabledTrue(UUID categoryId);

    long countByOriginalLanguageCodeAndEnabledTrue(String originalLanguageCode);

    @Query("select m.materialStatus as status, count(m) as total from Material m " +
            "where m.enabled = true group by m.materialStatus")
    List<StatusCount> countByStatus();

    @Query("select m.materialStatus as status, count(m) as total from Material m " +
            "where m.enabled = true and m.createdBy.id = :userId group by m.materialStatus")
    List<StatusCount> countByStatusForUser(@Param("userId") UUID userId);

    Page<Material> findByMaterialStatusAndEnabledTrue(MaterialStatus status, Pageable pageable);

    // материал, не удалённый мягким удалением
    Optional<Material> findByIdAndEnabledTrue(UUID id);

    // публичная страница материала
    Optional<Material> findBySlugAndMaterialStatusInAndEnabledTrue(String slug, List<MaterialStatus> statuses);

    // те же условия, что у публичного каталога
    @Query("select m.slug as slug, t.language.code as language, m.updatedAt as updatedAt " +
            "from Material m left join m.translations t " +
            "where m.enabled = true and m.slug is not null and m.materialStatus in :statuses " +
            "order by m.publishedAt desc, m.slug")
    List<PublishedPage> findPublishedPages(@Param("statuses") List<MaterialStatus> statuses, Limit limit);
}
